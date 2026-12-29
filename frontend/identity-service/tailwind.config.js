/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#fdf8f6',
          100: '#f9ece6',
          500: '#d96b43',
          600: '#c4552e',
          700: '#a34221',
          900: '#4a1d0f',
        },
      },
    },
  },
  plugins: [],
};
