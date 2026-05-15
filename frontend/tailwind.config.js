/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        ink: "#14281d",
        sand: "#f6f2e8",
        clay: "#a44a3f",
        moss: "#557c55",
        fog: "#e7ecef"
      },
      boxShadow: {
        panel: "0 20px 45px rgba(20, 40, 29, 0.12)"
      }
    }
  },
  plugins: []
};

