import { describe, it, expect } from 'vitest'
import { hasLatinLetters, sanitizeRussianText, storyPrompt } from '../src/index'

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
})
