import { useNavigate } from 'react-router-dom';
import type { ParcelFormValues } from '../../schemas';
import { useCreateParcel } from '../../hooks/useParcels';
import { useToast } from '../../contexts/ToastContext';
import { Card, CardTitle, PageHeader } from '../../components/common/Card';
import { ParcelForm } from '../../components/parcels/ParcelForm';
import { paths } from '../../routes/paths';
import { apiErrorMessage } from '../../utils/format';

export function CreateParcelPage() {
  const navigate = useNavigate();
  const { notify } = useToast();
  const create = useCreateParcel();

  const onSubmit = async (values: ParcelFormValues) => {
    try {
      const parcel = await create.mutateAsync({
        parcelType: values.parcelType,
        senderName: values.senderName,
        recipientName: values.recipientName,
        pickupLocation: values.pickupLocation,
        destination: values.destination,
        weight: values.weight,
      });
      notify({
        kind: 'success',
        title: 'Parcel registered',
        detail: `Tracking ID ${parcel.trackingId}`,
      });
      navigate(paths.customer.parcel(parcel.id));
    } catch (error) {
      notify({
        kind: 'error',
        title: 'Registration failed',
        detail: apiErrorMessage(error, 'Please check the form and try again.'),
      });
    }
  };

  return (
    <div className="max-w-3xl">
      <PageHeader
        title="Register a parcel"
        subtitle="Fill in the delivery details — you get a tracking code instantly."
      />
      <Card>
        <CardTitle>Delivery details</CardTitle>
        <ParcelForm
          onSubmit={onSubmit}
          submitting={create.isPending}
          submitLabel="Register parcel"
        />
      </Card>
    </div>
  );
}
