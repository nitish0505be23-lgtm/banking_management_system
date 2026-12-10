import { useLayoutEffect, useState } from "react";

const storageKey = "bankflow-theme";

function getInitialTheme() {
  const savedTheme = window.localStorage.getItem(storageKey);
  if (savedTheme === "light" || savedTheme === "dark") return savedTheme;
  return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
}

export function useTheme() {
  const [theme, setTheme] = useState(getInitialTheme);

  useLayoutEffect(() => {
    document.documentElement.dataset.theme = theme;
    window.localStorage.setItem(storageKey, theme);
  }, [theme]);

  function toggleTheme() {
    document.documentElement.dataset.themeTransition = "true";
    setTheme((currentTheme) => currentTheme === "dark" ? "light" : "dark");
  }

  return { theme, toggleTheme };
}
