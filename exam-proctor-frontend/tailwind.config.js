/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html","./src/**/*.{js,jsx,ts,tsx}"],
  theme: {
    extend: {
      fontFamily: {
        display: ['"Press Start 2P"', "system-ui", "sans-serif"],
        mono: ['"VT323"', "ui-monospace","SFMono-Regular","Menlo","monospace"],
        sans: ["Inter","ui-sans-serif","system-ui"]
      },
      colors: {
        phosphor: "#27F3FF",
        neonmag: "#FF4ECD",
        crt: { bg:"#0B0F14", card:"#11161E", line:"#1A2330" },
      },
      boxShadow: {
        neon: "0 0 12px rgba(39,243,255,0.35), 0 0 24px rgba(255,78,205,0.25)"
      },
      backgroundImage: {
        scanlines:
          "linear-gradient(rgba(255,255,255,0.035) 50%, rgba(0,0,0,0.035) 50%)",
      },
      backgroundSize: { scanlines: "100% 3px" },
    },
  },
  plugins: [],
};
