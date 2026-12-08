// Curated high-resolution imagery for real agricultural machinery categories
// Ensures visual excellence and resolves Supabase storage filenames into public URLs

export const CATEGORY_METADATA = {
  TRACTOR: {
    label: 'Tractors',
    image: 'https://images.unsplash.com/photo-1592982537447-7440770cbfc9?auto=format&fit=crop&w=1200&q=80',
    description: 'High-horsepower utility & row-crop tractors with precision GPS and PTO implements.',
    popularPower: '50 - 120 HP',
    avgRate: '₹2,500/day'
  },
  HARVESTER: {
    label: 'Combine Harvesters',
    image: 'https://images.unsplash.com/photo-1595974482597-4b8da8879bc5?auto=format&fit=crop&w=1200&q=80',
    description: 'Multi-crop combine harvesters engineered for minimal grain loss and fast turnarounds.',
    popularPower: 'Multi-Crop 100+ HP',
    avgRate: '₹6,000/day'
  },
  ROTAVATOR: {
    label: 'Rotavators & Tillers',
    image: 'https://images.unsplash.com/photo-1589923188900-85dae523342b?auto=format&fit=crop&w=1200&q=80',
    description: 'Heavy rotary tillers for efficient seedbed preparation and soil pulverization.',
    popularPower: '36 - 54 Blades',
    avgRate: '₹1,200/day'
  },
  CULTIVATOR: {
    label: 'Cultivators',
    image: 'https://images.unsplash.com/photo-1500937386664-56d1dfef3854?auto=format&fit=crop&w=1200&q=80',
    description: 'Spring loaded and rigid tine cultivators designed for secondary soil conditioning.',
    popularPower: '9 - 13 Tines',
    avgRate: '₹950/day'
  },
  SEED_DRILL: {
    label: 'Seed Drills & Planters',
    image: 'https://images.unsplash.com/photo-1560493676-04071c5f467b?auto=format&fit=crop&w=1200&q=80',
    description: 'Precision seed & fertilizer drills ensuring uniform depth and optimal germination.',
    popularPower: 'Zero-Till & Pneumatic',
    avgRate: '₹1,500/day'
  },
  SPRAYER: {
    label: 'Sprayers & Drones',
    image: 'https://images.unsplash.com/photo-1586771107445-d3ca888129ff?auto=format&fit=crop&w=1200&q=80',
    description: 'Boom sprayers, orchard mist blowers, and precision ag spray drones.',
    popularPower: 'Tractor Mounted & UAV',
    avgRate: '₹1,800/day'
  },
  PLOUGH: {
    label: 'Ploughs',
    image: 'https://images.unsplash.com/photo-1527842891421-42eec6e703ea?auto=format&fit=crop&w=1200&q=80',
    description: 'Hydraulic reversible MB ploughs and disc ploughs for primary tillage.',
    popularPower: '2 - 4 Bottom',
    avgRate: '₹1,100/day'
  },
  THRESHER: {
    label: 'Threshers',
    image: 'https://images.unsplash.com/photo-1574943320219-553eb213f72d?auto=format&fit=crop&w=1200&q=80',
    description: 'Multi-crop threshers suitable for wheat, paddy, maize, and pulses.',
    popularPower: 'P.T.O. Driven',
    avgRate: '₹1,400/day'
  },
  IRRIGATION: {
    label: 'Irrigation & Pumps',
    image: 'https://images.unsplash.com/photo-1530507629858-e4977d30e9e0?auto=format&fit=crop&w=1200&q=80',
    description: 'High-volume solar and diesel water pumps, drip reels, and sprinkler sets.',
    popularPower: '5 - 15 HP Engine',
    avgRate: '₹800/day'
  },
  OTHER: {
    label: 'Specialty Tools',
    image: 'https://images.unsplash.com/photo-1592982537447-7440770cbfc9?auto=format&fit=crop&w=1200&q=80',
    description: 'Laser land levelers, balers, post-hole diggers, and harvesting accessories.',
    popularPower: 'Various Specs',
    avgRate: '₹1,000/day'
  }
};

export const getEquipmentImageUrl = (imageUrl, category) => {
  if (imageUrl) {
    // 1. If it contains local /images/ path (even if erroneously prefixed by Supabase URL)
    const localIdx = imageUrl.indexOf('/images/');
    if (localIdx !== -1) {
      return encodeURI(imageUrl.substring(localIdx));
    }

    // 2. If it's already a full HTTP(S) URL or relative static asset path
    if (imageUrl.startsWith('http://') || imageUrl.startsWith('https://') || imageUrl.startsWith('/')) {
      return encodeURI(imageUrl);
    }

    // 3. If it is a filename stored in Supabase Storage (e.g. "uuid.jpg" or "uuid.png")
    const supabaseUrl = import.meta.env.VITE_SUPABASE_URL;
    const bucket = import.meta.env.VITE_SUPABASE_BUCKET || 'equipment-images';

    if (supabaseUrl) {
      // Clean trailing slash
      const base = supabaseUrl.replace(/\/+$/, '');
      return `${base}/storage/v1/object/public/${bucket}/${encodeURI(imageUrl)}`;
    }
  }

  // 4. Fallback gracefully to curated high-res category machinery photograph
  const cat = CATEGORY_METADATA[category] || CATEGORY_METADATA.TRACTOR;
  return cat.image;
};
