import { Hono } from 'hono'
import { cors } from 'hono/cors'
import { logger } from 'hono/logger'
import { jwt, sign } from 'hono/jwt'
import { z } from 'zod'

type Bindings = {
  GROQ_API_KEY: string
  OPENROUTER_API_KEY: string // <-- Добавлен ключ OpenRouter
  JWT_SECRET: string
  CLOUDFLARE_ACCOUNT_ID: string
  CF_AIG_TOKEN: string
  AI: Ai
  CACHE: KVNamespace
  DB: D1Database
}

type JwtUser = { sub: string }

const app = new Hono<{ Bindings: Bindings }>()

app.use('*', logger())
app.use('*', cors())

const errorResponse = (code: string, message: string, status: number, details?: unknown) =>
  Response.json({ error: { code, message, details } }, { status })

function systemPrompt(language: string): string {
  if (language === 'en') {
    return (
      'You are a city audio guide writer. You write vividly, concretely and without ' +
      'bureaucratic filler. Never invent facts that are not in the input. ' +
      'Write only in English. Never use Cyrillic letters: transliterate any ' +
      'Russian proper name into Latin letters.'
    )
  }
  return (
    'Ты автор городского аудиогида. Пишешь живо, конкретно и без канцелярита. ' +
    'Не выдумываешь факты, которых нет во входных данных. ' +
    'Пиши только по-русски, без английских слов и латиницы.'
  )
}

/**
 * The story prompt is exported so tests can check the guardrails that keep
 * sparse places (a school, a bare address) from turning into invented history.
 */
export function storyPrompt(language: string, context: string | null): string {
  if (language === 'en') {
    return [
      'You are a city audio guide writer. Write a story of exactly 4–5 sentences',
      'in English about the place the listener is standing next to.',
      'Write only in English. Never use Cyrillic letters: transliterate street,',
      'monument and district names into Latin letters.',
      'Start with a concrete detail: a name, date, material or purpose that appears in the facts.',
      'Do not start with "You are at..." and avoid generic phrases like "this place is part of the city\'s memory". For an ordinary house or a bare address, starting with the address is fine.',
      'Do not call the place central, iconic or important unless the facts say so.',
      'Do not speculate with words like "probably", "likely", "perhaps" or "seems"; if a fact is missing, leave it out.',
      'If the facts contain only a name and an address, do not invent the building\'s history: say what the place is, where it is and what is nearby in 3–4 sentences.',
      'If this is an ordinary residential building or a bare address, describe the building and name the nearby places from the "Nearby:" facts.',
      'If this is a school, hospital, library or similar institution, a short factual history is welcome when it is in the facts.',
      'Show what makes this place interesting here and now.',
      'Use only the facts below. If the facts are sparse, say what the place is and what is nearby, without inventing dates or events.',
      context ? `\n${context}` : '',
    ].join(' ')
  }
  return [
    'Ты — автор аудиопрогулки по городу. Напиши рассказ ровно из 4–5 предложений',
    'о месте, рядом с которым стоит слушатель.',
    'Пиши только по-русски. В тексте не должно быть ни одного английского слова и ни одной латинской буквы; даже название места передай по-русски.',
    'Начни с конкретной детали: имени, даты, материала, назначения — того, что есть в фактах.',
    'Не начинай со слов «Вы находитесь у…» и не используй общие фразы вроде «это место — часть памяти города». Для обычного дома или адреса можно начать с адреса.',
    'Не называй место центральным, культовым или важным, если этого нет в фактах; не пиши «в центре города», «в самом центре», «сердце города» без подтверждения в адресе или фактах.',
    'Не используй предположения: «вероятно», «возможно», «скорее всего», «по-видимому», «наверное», «кажется». Если факта нет, не додумывай его.',
    'Если в фактах только название и адрес, не выдумывай историю здания: скажи, что это за место, где оно находится и что рядом, в 3–4 предложениях.',
    'Если это обычный жилой дом или просто адрес, опиши здание и назови места рядом из фактов «Рядом: …».',
    'Если это школа, больница, библиотека или похожее учреждение, можешь дать краткую фактическую историю, если она есть в фактах.',
    'Покажи, чем это место интересно именно здесь и сейчас.',
    'Опирайся только на факты ниже. Если фактов мало, опиши видимое место и его роль в городской среде, не выдумывая даты и события.',
    context ? `\n${context}` : '',
  ].join(' ')
}

const LATIN_LETTERS = /[A-Za-z]/

// Small dictionary for the English words an LLM most often drops into a
// Russian sentence. The correction retry handles everything else; this keeps
// the last-resort cleanup readable instead of cutting a hole in the sentence.
const RUSSIAN_REPLACEMENTS: Array<[RegExp, string]> = [
  [/\bin the midst of\b/gi, 'в центре'],
  [/\bin midst of\b/gi, 'в центре'],
  [/\bin midst\b/gi, 'в центре'],
  [/\bmidst\b/gi, 'центре'],
  [/\bcity\b/gi, 'город'],
  [/\bstreet\b/gi, 'улица'],
  [/\bpark\b/gi, 'парк'],
  [/\bplace\b/gi, 'место'],
  [/\bbuilding\b/gi, 'здание'],
  [/\bhistory\b/gi, 'история'],
]

export function hasLatinLetters(text: string): boolean {
  return LATIN_LETTERS.test(text)
}

const CYRILLIC_LETTERS = /[\u0400-\u04FF]/

export function hasCyrillicLetters(text: string): boolean {
  return CYRILLIC_LETTERS.test(text)
}

const CYRILLIC_TO_LATIN: Record<string, string> = {
  а: 'a', б: 'b', в: 'v', г: 'g', д: 'd', е: 'e', ё: 'e', ж: 'zh',
  з: 'z', и: 'i', й: 'y', к: 'k', л: 'l', м: 'm', н: 'n', о: 'o',
  п: 'p', р: 'r', с: 's', т: 't', у: 'u', ф: 'f', х: 'kh', ц: 'ts',
  ч: 'ch', ш: 'sh', щ: 'shch', ъ: '', ы: 'y', ь: '', э: 'e', ю: 'yu',
  я: 'ya',
  А: 'A', Б: 'B', В: 'V', Г: 'G', Д: 'D', Е: 'E', Ё: 'E', Ж: 'Zh',
  З: 'Z', И: 'I', Й: 'Y', К: 'K', Л: 'L', М: 'M', Н: 'N', О: 'O',
  П: 'P', Р: 'R', С: 'S', Т: 'T', У: 'U', Ф: 'F', Х: 'Kh', Ц: 'Ts',
  Ч: 'Ch', Ш: 'Sh', Щ: 'Shch', Ъ: '', Ы: 'Y', Ь: '', Э: 'E', Ю: 'Yu',
  Я: 'Ya',
  і: 'i', ї: 'yi', є: 'ye', ґ: 'g',
  І: 'I', Ї: 'Yi', Є: 'Ye', Ґ: 'G',
}

/**
 * Last-resort cleanup for English text that still contains Cyrillic. The LLM
 * should transliterate names itself; this keeps the English screen readable
 * even when it does not.
 */
export function transliterateCyrillic(text: string): string {
  return Array.from(text)
    .map((char) => CYRILLIC_TO_LATIN[char] ?? char)
    .join('')
}

/**
 * Remove sentences that hedge instead of stating a fact. A sparse place should
 * say what it is and what is nearby, not "the building is probably typical".
 */
export function removeSpeculativeSentences(text: string, language: string): string {
  const pattern = language === 'en'
    ? /(\bprobably\b|\blikely\b|\bperhaps\b|\bseems\b|\bappears to\b|\bpresumably\b)/i
    : /(вероятно|возможно|скорее всего|по-видимому|наверное|кажется|предположительно)/i
  const sentences = text.match(/[^.!?]+[.!?]+/g)
  if (!sentences) return text
  const kept = sentences.filter((sentence) => !pattern.test(sentence))
  if (kept.length === 0) return text
  return kept.join(' ').replace(/\s+/g, ' ').trim()
}

/**
 * Deterministic last-resort cleanup for Russian story text. It should only run
 * when a correction retry also returned Latin characters.
 */
export function sanitizeRussianText(text: string): string {
  let cleaned = text
  for (const [pattern, replacement] of RUSSIAN_REPLACEMENTS) {
    cleaned = cleaned.replace(pattern, replacement)
  }
  return cleaned
    .replace(/[A-Za-z][A-Za-z'’-]*/g, ' ')
    .replace(/\s+([,.;:!?])/g, '$1')
    .replace(/([,.;:!?])(?=[^\s])/g, '$1 ')
    .replace(/\s{2,}/g, ' ')
    .trim()
}

async function generateStoryText(
  env: Bindings,
  prompt: string,
  language: string
): Promise<string> {
  const text = await generateWithLlm(env, prompt, language)
  if (language === 'en' && hasCyrillicLetters(text)) {
    try {
      const corrected = await generateWithLlm(
        env,
        'Rewrite the following city story in English. Replace every Cyrillic ' +
          'name with a Latin transliteration, keep the meaning and 4–5 ' +
          'sentences. Return only the finished text.\n\n' +
          text,
        'en'
      )
      if (!hasCyrillicLetters(corrected)) return corrected
      return transliterateCyrillic(corrected)
    } catch {
      return transliterateCyrillic(text)
    }
  }
  if (language !== 'ru' || !hasLatinLetters(text)) return text

  try {
    const corrected = await generateWithLlm(
      env,
      'Перепиши следующий рассказ по-русски. Замени все английские слова и ' +
        'латинские буквы русскими, сохрани смысл и объём 4–5 предложений. ' +
        'Верни только готовый текст без пояснений.\n\n' +
        text,
      'ru'
    )
    if (!hasLatinLetters(corrected)) return corrected
    return sanitizeRussianText(corrected)
  } catch {
    return sanitizeRussianText(text)
  }
}

async function generateWithLlm(
  env: Bindings,
  prompt: string,
  language: string
): Promise<string> {
  const errors: string[] = []
  const system = systemPrompt(language)

  if (env.AI) {
    try {
      const response = (await env.AI.run('@cf/meta/llama-3.3-70b-instruct-fp8-fast', {
        messages: [
          { role: 'system', content: system },
          { role: 'user', content: prompt },
        ],
        temperature: 0.55,
        max_tokens: 700,
      })) as { response?: string }
      const text = response.response?.trim()
      if (text) return text
      errors.push('Workers AI returned empty text')
    } catch (error: any) {
      errors.push(`Workers AI failed: ${error.message}`)
    }
  }

  if (env.GROQ_API_KEY) {
    try {
      const response = await fetch('https://api.groq.com/openai/v1/chat/completions', {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${env.GROQ_API_KEY}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          model: 'llama-3.3-70b-versatile',
          messages: [
            { role: 'system', content: system },
            { role: 'user', content: prompt },
          ],
          temperature: 0.55,
          max_tokens: 600,
        }),
        signal: AbortSignal.timeout(20000),
      })
      if (response.ok) {
        const data = (await response.json()) as any
        const text = data.choices?.[0]?.message?.content?.trim()
        if (text) return text
        errors.push('Groq returned empty text')
      } else {
        errors.push(`Groq ${response.status}: ${await response.text()}`)
      }
    } catch (error: any) {
      errors.push(`Groq fetch failed: ${error.message}`)
    }
  }

  if (env.OPENROUTER_API_KEY) {
    try {
      const response = await fetch('https://openrouter.ai/api/v1/chat/completions', {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${env.OPENROUTER_API_KEY}`,
          'Content-Type': 'application/json',
          'HTTP-Referer': 'https://citylisten-api.citylisten.workers.dev',
          'X-Title': 'CityListen',
        },
        body: JSON.stringify({
          model: 'meta-llama/llama-3.3-70b-instruct:free',
          messages: [
            { role: 'system', content: system },
            { role: 'user', content: prompt },
          ],
          temperature: 0.55,
          max_tokens: 600,
        }),
        signal: AbortSignal.timeout(20000),
      })
      if (response.ok) {
        const data = (await response.json()) as any
        const text = data.choices?.[0]?.message?.content?.trim()
        if (text) return text
        errors.push('OpenRouter returned empty text')
      } else {
        errors.push(`OpenRouter ${response.status}: ${await response.text()}`)
      }
    } catch (error: any) {
      errors.push(`OpenRouter fetch failed: ${error.message}`)
    }
  }

  if (env.CLOUDFLARE_ACCOUNT_ID && env.CF_AIG_TOKEN) {
    try {
      const response = await fetch(
        `https://api.cloudflare.com/client/v4/accounts/${env.CLOUDFLARE_ACCOUNT_ID}/ai/run/@cf/meta/llama-3.3-70b-instruct-fp8-fast`,
        {
          method: 'POST',
          headers: {
            Authorization: `Bearer ${env.CF_AIG_TOKEN}`,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            messages: [
              { role: 'system', content: system },
              { role: 'user', content: prompt },
            ],
            temperature: 0.55,
            max_tokens: 600,
          }),
          signal: AbortSignal.timeout(20000),
        }
      )
      if (response.ok) {
        const data = (await response.json()) as any
        const text = data.result?.response?.trim()
        if (text) return text
        errors.push('Cloudflare AI returned empty text')
      } else {
        errors.push(`Cloudflare AI ${response.status}: ${await response.text()}`)
      }
    } catch (error: any) {
      errors.push(`Cloudflare AI fetch failed: ${error.message}`)
    }
  }

  throw new Error(errors.join('; ') || 'No LLM provider configured')
}

app.get('/health', (c) =>
  c.json({ status: 'ok', version: '1.0.0', timestamp: new Date().toISOString() })
)

app.post('/v1/auth/anonymous', async (c) => {
  try {
    const userId = `anon_${crypto.randomUUID()}`
    const payload = {
      sub: userId,
      exp: Math.floor(Date.now() / 1000) + 60 * 60 * 24 * 30
    }
    const token = await sign(payload, c.env.JWT_SECRET)
    return c.json({
      token: token,
      userId: userId,
      expiresIn: 60 * 60 * 24 * 30
    })
  } catch (error) {
    return c.json({ error: "Failed to generate token" }, 500)
  }
})

// ---------- 1. АВТОРИЗАЦИЯ (JWT) ----------
app.use('/v1/*', async (c, next) => {
  const jwtMiddleware = jwt({ 
    secret: c.env.JWT_SECRET,
    alg: 'HS256'
  })
  return jwtMiddleware(c, next)
})

// ---------- ОГРАНИЧЕНИЕ ЧАСТОТЫ ЗАПРОСОВ (RATE LIMIT) ----------
app.use('/v1/*', async (c, next) => {
  const ip = c.req.header('CF-Connecting-IP') || 'unknown'
  const key = `ratelimit:${ip}`
  
  const currentStr = await c.env.CACHE.get(key)
  const current = currentStr ? parseInt(currentStr, 10) : 0

  if (current >= 30) {
    return errorResponse('RATE_LIMIT_EXCEEDED', 'Too many requests, please try again later', 429)
  }

  await c.env.CACHE.put(key, (current + 1).toString(), { expirationTtl: 60 })
  await next()
})

// ---------- 2. ВАЛИДАЦИЯ ----------
const generateSchema = z.object({
  placeId: z.string().min(1),
  language: z.enum(['ru', 'en']),
  placeName: z.string().max(200).optional(),
  placeType: z.string().max(50).optional(),
  address: z.string().max(300).optional(),
  facts: z.array(z.string().max(1500)).max(4).optional(),
})

const historySchema = z.object({
  storyId: z.string().min(1),
})

// ==========================================
// 3. КОД С ИСПОЛЬЗОВАНИЕМ D1 И RLS
// ==========================================

// --- CRUD для STORIES ---

app.post('/v1/stories', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const body = await c.req.json().catch(() => null)
  const parsed = generateSchema.safeParse(body)

  if (!parsed.success) return errorResponse('VALIDATION_ERROR', 'Invalid body', 400, parsed.error.flatten())
  const { placeId, language, placeName, placeType, address, facts } = parsed.data

  // v9: sparse stories now say what the place is and what is nearby, without
  // generic "role in the city" filler.
  const cacheKey = `story:v9:${placeId}:${language}`
  const cached = await c.env.CACHE.get(cacheKey, 'json') as { text?: string; title?: string } | null
  const cachedText = cached?.text?.trim() ?? ''
  const cachedIsValid = cachedText.length > 0 &&
    (language !== 'ru' || !hasLatinLetters(cachedText)) &&
    (language !== 'en' || !hasCyrillicLetters(cachedText))

  let text = cachedIsValid ? cachedText : ''
  let title = cached?.title ?? placeName ??
    (language === 'en' ? 'A story about this place' : 'Рассказ о месте')
  const storyId = `story_${crypto.randomUUID()}`
  const now = new Date().toISOString()

  if (!cachedIsValid) {
    const context = [
      placeName ? `${language === 'en' ? 'Name' : 'Название'}: ${placeName}` : null,
      placeType ? `${language === 'en' ? 'Place type' : 'Тип места'}: ${placeType}` : null,
      address ? `${language === 'en' ? 'Address' : 'Адрес'}: ${address}` : null,
      facts?.length
        ? `${language === 'en' ? 'Known facts' : 'Известные факты'}:\n` +
          facts.map((fact) => `- ${fact}`).join('\n')
        : null,
    ].filter(Boolean).join('\n')

    const prompt = storyPrompt(language, context)

    try {
      text = removeSpeculativeSentences(
        await generateStoryText(c.env, prompt, language),
        language
      )
      if (!text) {
        return errorResponse('UPSTREAM_ERROR', 'LLM returned empty text', 502)
      }
      await c.env.CACHE.put(cacheKey, JSON.stringify({ text, title }), { expirationTtl: 86400 })
    } catch (err: any) {
      console.error('LLM Error:', err)
      return errorResponse('UPSTREAM_ERROR', `LLM error: ${err.message}`, 502)
    }
  }

  await c.env.DB.prepare(
    'INSERT INTO stories (id, user_id, place_id, title, text, language, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)'
  ).bind(storyId, user.sub, placeId, title, text, language, now).run()

  return c.json({ id: storyId, placeId, title, text, language, createdAt: now, cached: !!cached })
})

app.get('/v1/stories', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const { results } = await c.env.DB.prepare(
    'SELECT * FROM stories WHERE user_id = ? ORDER BY created_at DESC'
  ).bind(user.sub).all()
  return c.json({ items: results })
})

app.get('/v1/stories/:id', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const id = c.req.param('id')
  const { results } = await c.env.DB.prepare(
    'SELECT * FROM stories WHERE id = ? AND user_id = ?'
  ).bind(id, user.sub).all()

  if (results.length === 0) return errorResponse('NOT_FOUND', 'Story not found or access denied', 404)
  return c.json(results[0])
})

app.delete('/v1/stories/:id', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const id = c.req.param('id')
  const { meta } = await c.env.DB.prepare(
    'DELETE FROM stories WHERE id = ? AND user_id = ?'
  ).bind(id, user.sub).run()

  if (meta.changes === 0) return errorResponse('NOT_FOUND', 'Story not found or access denied', 404)
  return c.body(null, 204)
})

// --- CRUD для HISTORY ---

app.post('/v1/history', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const body = await c.req.json().catch(() => null)
  const parsed = historySchema.safeParse(body)
  
  if (!parsed.success) return errorResponse('VALIDATION_ERROR', 'Invalid body', 400)

  const histId = `hist_${crypto.randomUUID()}`
  const now = new Date().toISOString()

  await c.env.DB.prepare(
    'INSERT INTO history (id, user_id, story_id, listened_at) VALUES (?, ?, ?, ?)'
  ).bind(histId, user.sub, parsed.data.storyId, now).run()

  return c.json({ id: histId, storyId: parsed.data.storyId, listenedAt: now }, 201)
})

app.get('/v1/history', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const page = Math.max(1, parseInt(c.req.query('page') ?? '1'))
  const limit = Math.min(100, Math.max(1, parseInt(c.req.query('limit') ?? '20')))
  const offset = (page - 1) * limit

  const { results } = await c.env.DB.prepare(
    'SELECT * FROM history WHERE user_id = ? ORDER BY listened_at DESC LIMIT ? OFFSET ?'
  ).bind(user.sub, limit, offset).all()

  return c.json({ items: results, page, limit })
})

app.delete('/v1/history/:id', async (c) => {
  const user = c.get('jwtPayload') as JwtUser
  const id = c.req.param('id')

  const { meta } = await c.env.DB.prepare(
    'DELETE FROM history WHERE id = ? AND user_id = ?'
  ).bind(id, user.sub).run()

  if (meta.changes === 0) return errorResponse('NOT_FOUND', 'History item not found', 404)
  return c.body(null, 204)
})

export default app