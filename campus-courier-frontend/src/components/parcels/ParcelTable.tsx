import { Link } from 'react-router-dom';
import type { ParcelResponse } from '../../types';
import { ParcelTypeBadge, StatusBadge } from '../common/Badge';
import { EmptyState } from '../common/States';
import { Table } from '../common/Table';

/** Clickable parcel rows. `details` builds the row link per role area. */
export function ParcelTable({
  parcels,
  details,
  emptyTitle = 'No parcels yet',
  emptyDetail = 'When parcels appear here, you can open each one for full tracking details.',
}: {
  parcels: ParcelResponse[];
  details: (id: string) => string;
  emptyTitle?: string;
  emptyDetail?: string;
}) {
  return (
    <Table<ParcelResponse>
      rows={parcels}
      empty={<EmptyState title={emptyTitle} detail={emptyDetail} />}
      columns={[
        {
          header: 'Tracking ID',
          render: (row) => (
            <Link
              to={details(row.id)}
              className="font-mono text-[13px] font-medium text-accent-700 hover:underline"
            >
              {row.trackingId}
            </Link>
          ),
        },
        {
          header: 'Route',
          render: (row) => (
            <span className="text-slate-600">
              {row.pickupLocation} <span aria-hidden>→</span> {row.destination}
            </span>
          ),
        },
        {
          header: 'Type',
          render: (row) => <ParcelTypeBadge type={row.parcelType} />,
        },
        {
          header: 'Status',
          render: (row) => <StatusBadge status={row.status} />,
        },
      ]}
    />
  );
}
