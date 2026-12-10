import { Moon, Sun } from "lucide-react";

export default function ThemeToggle({ theme, onToggle, compact = false }) {
  const isDark = theme === "dark";

  return (
    <button
      aria-label={`Switch to ${isDark ? "light" : "dark"} mode`}
      aria-pressed={isDark}
      className={`theme-toggle ${isDark ? "theme-toggle-dark" : ""} ${compact ? "theme-toggle-compact" : ""}`}
      onClick={onToggle}
      title={`Switch to ${isDark ? "light" : "dark"} mode`}
      type="button"
    >
      <span aria-hidden="true" className="theme-toggle-icon">
        <Sun className="theme-icon-sun" size={16} />
        <Moon className="theme-icon-moon" size={16} />
      </span>
      {!compact && <span className="theme-toggle-label">{isDark ? "Light" : "Dark"}</span>}
    </button>
  );
}
