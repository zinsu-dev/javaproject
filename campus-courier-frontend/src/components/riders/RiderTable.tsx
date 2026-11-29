import { Link } from 'react-router-dom';
import type { RiderResponse } from '../../types';
import { AvailabilityBadge } from '../common/Badge';
import { EmptyState } from '../common/States';
import { Table } from '../common/Table';

export function RiderTable({
  riders,
  details,
}: {
  riders: RiderResponse[];
  details: (id: string) => string;
}) {
  return (
    <Table<RiderResponse>
      rows={riders}
      empty={
        <EmptyState
          title="No riders yet"
          detail="Provision the first rider login — a dispatch profile is created and linked automatically."
        />
      }
      columns={[
        {
          header: 'Name',
          render: (row) => (
            <Link
              to={details(row.id)}
              className="font-medium text-navy-900 hover:underline"
            >
              {row.fullName}
            </Link>
          ),
        },
        {
          header: 'Phone',
          render: (row) => <span className="text-slate-600">{row.phoneNumber}</span>,
        },
        {
          header: 'Status',
          render: (row) => <AvailabilityBadge available={row.available} />,
        },
      ]}
    />
  );
}
