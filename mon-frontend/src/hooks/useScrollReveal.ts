import { useEffect, useRef } from 'react'

/** Reveals matching dashboard surfaces as they enter the viewport. */
export function useScrollReveal<T extends HTMLElement>(selector: string) {
  const rootRef = useRef<T>(null)

  useEffect(() => {
    const root = rootRef.current
    if (!root) return

    const candidates = (node: ParentNode): HTMLElement[] => {
      const matches = Array.from(node.querySelectorAll<HTMLElement>(selector))
      if (node instanceof HTMLElement && node.matches(selector)) matches.unshift(node)
      return matches
    }

    const surfaces = new Set<HTMLElement>()
    let observer: IntersectionObserver | null = null
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

    if (!reducedMotion && 'IntersectionObserver' in window) {
      observer = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return
          entry.target.classList.add('is-revealed')
          observer?.unobserve(entry.target)
        })
      }, { threshold: 0.08, rootMargin: '0px 0px -32px 0px' })
    }

    const observe = (nodes: HTMLElement[]) => {
      nodes.forEach((element) => {
        if (surfaces.has(element)) return
        surfaces.add(element)
        if (!observer) {
          element.classList.add('is-revealed')
          return
        }
        element.style.setProperty('--reveal-delay', `${(surfaces.size - 1) % 5 * 55}ms`)
        element.classList.add('scroll-reveal')
        observer.observe(element)
      })
    }

    observe(candidates(root))
    const mutations = new MutationObserver((records) => {
      records.forEach((record) => record.addedNodes.forEach((node) => {
        if (node instanceof HTMLElement) observe(candidates(node))
      }))
    })
    mutations.observe(root, { childList: true, subtree: true })

    return () => {
      mutations.disconnect()
      observer?.disconnect()
    }
  }, [selector])

  return rootRef
}
