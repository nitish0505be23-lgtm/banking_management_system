/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,jsx}"],
  theme: {
    extend: {
      colors: {
        ink: "#0d1b32",
        blue: {
          50: "#eff6ff",
          100: "#dceaff",
          500: "#3978f6",
          600: "#2463eb",
          700: "#1d4ed8",
        },
      },
      fontFamily: {
        sans: ["DM Sans", "sans-serif"],
        display: ["Manrope", "sans-serif"],
      },
      boxShadow: {
        card: "0 18px 60px rgba(17, 38, 76, 0.08)",
      },
    },
  },
  plugins: [],
};
