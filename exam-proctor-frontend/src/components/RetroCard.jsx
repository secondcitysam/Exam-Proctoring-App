export default function RetroCard({ className="", children }) {
  return (
    <div className={`rounded-2xl border border-crt-line bg-crt-card/80 p-4 shadow ${className}`}>
      {children}
    </div>
  );
}
