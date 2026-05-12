import { useState, useEffect, useRef } from 'react';

interface UseTypewriterOptions {
  speed?: number;
  resetKey?: string | number;
}

export function useTypewriter(
  content: string,
  enabled: boolean,
  options?: UseTypewriterOptions,
): { visibleText: string; isAnimating: boolean } {
  const speed = options?.speed ?? 30;
  const resetKey = options?.resetKey;
  const [visibleIndex, setVisibleIndex] = useState(0);
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  // Reset on content change or resetKey change
  useEffect(() => {
    setVisibleIndex(0);
  }, [content, resetKey]);

  // Animate character by character
  useEffect(() => {
    if (!enabled) {
      setVisibleIndex(content.length);
      return;
    }

    if (visibleIndex >= content.length) return;

    timerRef.current = setTimeout(() => {
      setVisibleIndex((prev) => Math.min(prev + 1, content.length));
    }, speed);

    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
    };
  }, [enabled, visibleIndex, content.length, speed]);

  // Cleanup on unmount
  useEffect(() => {
    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
    };
  }, []);

  const visibleText = content.slice(0, visibleIndex);
  const isAnimating = enabled && visibleIndex < content.length;

  return { visibleText, isAnimating };
}
