import { useLayoutEffect, useRef, useState } from "react";
import { flushSync } from "react-dom";

const storageKey = "bankflow-theme";

function getInitialTheme() {
  const savedTheme = window.localStorage.getItem(storageKey);
  if (savedTheme === "light" || savedTheme === "dark") return savedTheme;
  return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
}

export function useTheme() {
  const [theme, setTheme] = useState(getInitialTheme);
  const fallbackTimer = useRef(null);

  useLayoutEffect(() => {
    document.documentElement.dataset.theme = theme;
    window.localStorage.setItem(storageKey, theme);
  }, [theme]);

  function toggleTheme(event) {
    const root = document.documentElement;
    const nextTheme = theme === "dark" ? "light" : "dark";
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const bounds = event?.currentTarget?.getBoundingClientRect();
    const hasPointerPosition = event?.detail !== 0
      && Number.isFinite(event?.clientX)
      && Number.isFinite(event?.clientY);
    const centerX = hasPointerPosition ? event.clientX : bounds ? bounds.left + bounds.width / 2 : window.innerWidth / 2;
    const centerY = hasPointerPosition ? event.clientY : bounds ? bounds.top + bounds.height / 2 : window.innerHeight / 2;
    const radius = Math.hypot(
      Math.max(centerX, window.innerWidth - centerX),
      Math.max(centerY, window.innerHeight - centerY),
    );

    root.style.setProperty("--theme-transition-x", `${centerX}px`);
    root.style.setProperty("--theme-transition-y", `${centerY}px`);
    root.style.setProperty("--theme-transition-radius", `${radius}px`);

    if (!reduceMotion && typeof document.startViewTransition === "function") {
      document.startViewTransition(() => {
        flushSync(() => setTheme(nextTheme));
      });
      return;
    }

    if (!reduceMotion) {
      root.dataset.themeTransition = "true";
      window.clearTimeout(fallbackTimer.current);
      fallbackTimer.current = window.setTimeout(() => {
        delete root.dataset.themeTransition;
      }, 360);
    }

    setTheme(nextTheme);
  }

  return { theme, toggleTheme };
}
