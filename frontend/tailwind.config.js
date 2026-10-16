/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        forest: {
          900: '#12372A',
          800: '#174233',
          700: '#1C4D3C',
        },
        emerald: {
          800: '#16523B',
          700: '#1E6B4E',
          600: '#258561',
        },
        lime: {
          accent: '#C8F169',
          hover: '#b5dd55',
          soft: '#EAF9C4',
        },
        ivory: '#F7F6F0',
        charcoal: {
          900: '#141A17',
          800: '#1C2520',
          700: '#28332C',
        },
        sage: {
          50: '#F5F7F3',
          100: '#E4EBDD',
          200: '#CFDEC4',
          300: '#B6CBA8',
        }
      },
      fontFamily: {
        sans: ['DM Sans', 'Inter', 'system-ui', 'sans-serif'],
        display: ['Manrope', 'DM Sans', 'sans-serif'],
      },
      boxShadow: {
        'subtle': '0 4px 20px -2px rgba(18, 55, 42, 0.06)',
        'premium': '0 20px 40px -15px rgba(18, 55, 42, 0.12)',
        'glow-lime': '0 0 25px rgba(200, 241, 105, 0.35)',
      }
    },
  },
  plugins: [],
}
