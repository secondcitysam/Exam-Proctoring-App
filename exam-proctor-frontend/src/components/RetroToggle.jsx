export default function RetroToggle({ label, checked, onChange, helper, extra }) {
  return (
    <div className="rounded-xl border border-crt-line bg-crt-card/70 p-3">
      <label className="flex items-start gap-3">
        <input
          type="checkbox"
          className="mt-1 h-4 w-4 accent-phosphor"
          checked={checked}
          onChange={(e)=>onChange?.(e.target.checked)}
        />
        <div>
          <div className="text-white">{label}</div>
          {helper && <div className="text-xs text-white/60">{helper}</div>}
        </div>
      </label>
      {extra}
    </div>
  );
}
