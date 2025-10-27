export default function TopNav() {
  return (
    <div className="sticky top-0 z-40 border-b border-crt-line bg-[#0b0f14cc] backdrop-blur">
      <div className="mx-auto flex h-14 max-w-7xl items-center justify-between px-4">
        <div className="flex items-center gap-3">
          <div className="h-6 w-6 rounded-full bg-phosphor shadow-neon" />
          <span className="font-display text-sm tracking-wider text-phosphor">
            EXAMSECURE
          </span>
        </div>
        <div className="hidden gap-4 sm:flex text-sm text-white/80">
          <a href="/student/home" className="hover:text-phosphor transition">Student</a>
          <a href="/admin/home" className="hover:text-phosphor transition">Admin</a>
          <a href="/login" className="hover:text-phosphor transition">Login</a>
          <a href="/register" className="hover:text-phosphor transition">Sign Up</a>
        </div>
      </div>
    </div>
  );
}
