/** Central route catalogue — every <Link> in the app uses these. */
export const paths = {
  home: '/',
  login: '/login',
  register: '/register',
  customer: {
    root: '/customer',
    create: '/customer/parcels/new',
    pricing: '/customer/pricing',
    track: '/customer/track',
    history: '/customer/history',
    parcel: (id: string) => `/customer/parcels/${id}`,
  },
  admin: {
    root: '/admin',
    parcels: '/admin/parcels',
    parcel: (id: string) => `/admin/parcels/${id}`,
    riders: '/admin/riders',
    rider: (id: string) => `/admin/riders/${id}`,
    assign: '/admin/assign',
    deliveries: '/admin/deliveries',
  },
  rider: {
    root: '/rider',
    parcels: '/rider/parcels',
    parcel: (id: string) => `/rider/parcels/${id}`,
    profile: '/rider/profile',
  },
} as const;
