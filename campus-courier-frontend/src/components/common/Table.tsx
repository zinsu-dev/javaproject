import type { ReactNode } from 'react';

interface Column<T> {
  header: string;
  render: (row: T) => ReactNode;
  className?: string;
}

/**
 * Minimal responsive data table. Horizontally scrolls on small screens
 * instead of breaking the layout.
 */
export function Table<T extends { id: string }>({
  columns,
  rows,
  empty,
  keyOf,
}: {
  columns: Column<T>[];
  rows: T[];
  empty: ReactNode;
  keyOf?: (row: T) => string;
}) {
  if (rows.length === 0) return <>{empty}</>;
  return (
    <div className="overflow-x-auto rounded-card border border-slate-200 bg-surface">
      <table className="w-full min-w-[640px] border-collapse text-left text-sm">
        <thead>
          <tr className="border-b border-slate-200 bg-slate-50">
            {columns.map((column) => (
              <th
                key={column.header}
                className="px-4 py-3 text-xs font-medium uppercase tracking-wider text-slate-500"
              >
                {column.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr
              key={keyOf ? keyOf(row) : row.id}
              className="border-b border-slate-100 last:border-0 hover:bg-slate-50/60"
            >
              {columns.map((column) => (
                <td key={column.header} className={`px-4 py-3 ${column.className ?? ''}`}>
                  {column.render(row)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
