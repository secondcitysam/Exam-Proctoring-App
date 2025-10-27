import TopNav from "./TopNav";
export default function PageShell({ children, title, subtitle }) {
  return (
    <div className="min-h-dvh crt">
      <TopNav />
      <main className="mx-auto max-w-7xl px-4 py-6">
        {title && (
          <header className="mb-4">
            <h1 className="font-display text-lg text-white">{title}</h1>
            {subtitle && <p className="text-white/60 text-sm">{subtitle}</p>}
          </header>
        )}
        {children}
      </main>
    </div>
  );
}
