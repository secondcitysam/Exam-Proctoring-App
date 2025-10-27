export default function DataTable({ headers=[], children, minWidth=720 }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full border-separate border-spacing-0" style={{ minWidth }}>
        <thead>
          <tr className="text-left">
            {headers.map((h,i)=>(
              <th key={i} className="border-b border-crt-line px-3 py-2 text-white/70 font-normal">
                {h}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="text-white/90">
          {children}
        </tbody>
      </table>
    </div>
  );
}
