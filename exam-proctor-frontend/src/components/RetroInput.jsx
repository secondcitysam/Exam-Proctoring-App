export function RetroInput(props) {
  return (
    <input
      {...props}
      className={`rounded-lg border border-crt-line bg-crt-card/70 px-3 py-2 text-white outline-none
                  focus:ring-1 focus:ring-phosphor placeholder:text-white/40 ${props.className||""}`}
    />
  );
}
export function RetroSelect(props) {
  return (
    <select
      {...props}
      className={`rounded-lg border border-crt-line bg-crt-card/70 px-3 py-2 text-white outline-none
                  focus:ring-1 focus:ring-phosphor ${props.className||""}`}
    />
  );
}
export function RetroTextArea(props) {
  return (
    <textarea
      {...props}
      className={`rounded-lg border border-crt-line bg-crt-card/70 px-3 py-2 text-white outline-none
                  focus:ring-1 focus:ring-phosphor placeholder:text-white/40 ${props.className||""}`}
    />
  );
}
export function RetroButton({ children, className="", ...rest }) {
  return (
    <button
      {...rest}
      className={`rounded-xl border border-crt-line bg-crt-card/80 px-4 py-2 text-white/90
                  hover:text-phosphor disabled:opacity-50 ${className}`}
    >
      {children}
    </button>
  );
}
