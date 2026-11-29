import { describe, it, expect } from 'vitest'
import {
  hasCyrillicLetters,
  hasLatinLetters,
  removeSpeculativeSentences,
  sanitizeRussianText,
  storyPrompt,
  transliterateCyrillic,
} from '../src/index'

describe('Russian story text', () => {
  it('detects Latin letters mixed into Russian text', () => {
    expect(hasLatinLetters('природой в midst городской суеты')).toBe(true)
    expect(hasLatinLetters('природой в центре городской суеты')).toBe(false)
  })

  it('replaces a common English phrase without breaking the sentence', () => {
    const text = 'Можно насладиться природой в midst городской суеты.'
    expect(sanitizeRussianText(text)).toBe(
      'Можно насладиться природой в центре городской суеты.'
    )
  })

  it('removes any remaining Latin words', () => {
    const text = 'Колледж open для студентов, рядом есть park.'
    expect(hasLatinLetters(sanitizeRussianText(text))).toBe(false)
  })
})

describe('Story prompt guardrails', () => {
  it('forbids invented centrality for sparse Russian facts', () => {
    const prompt = storyPrompt('ru', null)
    expect(prompt).toContain('«в самом центре»')
    expect(prompt).toContain('только название и адрес')
  })

  it('asks English stories not to invent importance', () => {
    const prompt = storyPrompt('en', null)
    expect(prompt).toContain('Do not call the place central')
    expect(prompt).toContain('only a name and an address')
  })

  it('forbids Cyrillic letters in English stories', () => {
    const prompt = storyPrompt('en', null)
    expect(prompt).toContain('Never use Cyrillic letters')
  })

  it('asks for a neighborhood story at an ordinary address', () => {
    const ru = storyPrompt('ru', null)
    expect(ru).toContain('обычный жилой дом')
    expect(ru).toContain('Рядом:')
    expect(ru).toContain('школа, больница')

    const en = storyPrompt('en', null)
    expect(en).toContain('ordinary residential building')
    expect(en).toContain('Nearby:')
    expect(en).toContain('school, hospital')
  })

  it('forbids speculation in sparse stories', () => {
    expect(storyPrompt('ru', null)).toContain('Не используй предположения')
    expect(storyPrompt('en', null)).toContain('Do not speculate')
  })
})

describe('Speculation cleanup', () => {
  it('drops a speculative Russian sentence but keeps the facts', () => {
    const text =
      'Детский сад стоит на улице Павла Орлова. ' +
      'Здание, вероятно, типовое. ' +
      'Рядом находится жилой дом.'
    expect(removeSpeculativeSentences(text, 'ru')).toBe(
      'Детский сад стоит на улице Павла Орлова. Рядом находится жилой дом.'
    )
  })

  it('drops a speculative English sentence', () => {
    const text =
      'The school stands on a quiet street. ' +
      'The building is probably typical. ' +
      'A park is nearby.'
    expect(removeSpeculativeSentences(text, 'en')).toBe(
      'The school stands on a quiet street. A park is nearby.'
    )
  })
})

describe('English story text', () => {
  it('detects Cyrillic letters mixed into English text', () => {
    expect(hasCyrillicLetters('Nearby, Ивановский съезд connects the streets.')).toBe(true)
    expect(hasCyrillicLetters('Nearby, Ivanovskiy sezd connects the streets.')).toBe(false)
  })

  it('transliterates a Russian street name', () => {
    expect(transliterateCyrillic('Ивановский съезд')).toBe('Ivanovskiy sezd')
  })
})
