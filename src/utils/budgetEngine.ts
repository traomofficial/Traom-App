import { CurrencyCode } from '../types/traom';
import { CURATED_CITY_COORDS, EXPLORE_DESTINATIONS, findDestinationMatch } from '../data/destinations';

export type TravelStyleTier = 'BACKPACKER' | 'BUDGET' | 'COMFORT' | 'LUXURY';
export type TransportPreference = 'BIKE' | 'CAR' | 'BUS' | 'TRAIN' | 'FLIGHT';
export type IrctcTrainClass = 'SL' | '3E' | '3A' | '2A' | 'CC';
export type BusCoachType = 'ORDINARY' | 'AC_SEATER' | 'VOLVO_SLEEPER';
export type TripSeasonTier = 'OFF_SEASON' | 'NORMAL' | 'PEAK';

export const TRAVEL_STYLE_TIERS: Array<{ id: TravelStyleTier; label: string; subtitle: string; multiplier: number }> = [
  { id: 'BACKPACKER', label: 'Backpacker', subtitle: 'Hostels & buses', multiplier: 0.65 },
  { id: 'BUDGET', label: 'Budget', subtitle: 'Standard stays', multiplier: 1.0 },
  { id: 'COMFORT', label: 'Comfort', subtitle: '3★–4★ hotels', multiplier: 1.65 },
  { id: 'LUXURY', label: 'Luxury', subtitle: 'Resorts & cabs', multiplier: 2.85 },
];

export const IRCTC_CLASSES: Array<{ id: IrctcTrainClass; label: string; perKm: number }> = [
  { id: 'SL', label: 'Sleeper (SL)', perKm: 0.58 },
  { id: '3E', label: '3AC Eco (3E)', perKm: 1.15 },
  { id: '3A', label: 'AC 3-Tier (3A)', perKm: 1.38 },
  { id: '2A', label: 'AC 2-Tier (2A)', perKm: 1.98 },
  { id: 'CC', label: 'Chair Car (CC)', perKm: 1.25 },
];

export const BUS_COACHES: Array<{ id: BusCoachType; label: string; perKm: number }> = [
  { id: 'ORDINARY', label: 'State / Ord', perKm: 1.05 },
  { id: 'AC_SEATER', label: 'AC Seater', perKm: 1.55 },
  { id: 'VOLVO_SLEEPER', label: 'Volvo AC', perKm: 2.35 },
];

export const SEASON_TIERS: Array<{ id: TripSeasonTier; label: string; badge: string; hotelFactor: number; foodFactor: number }> = [
  { id: 'OFF_SEASON', label: 'Off-Season', badge: '-20%', hotelFactor: 0.8, foodFactor: 0.92 },
  { id: 'NORMAL', label: 'Normal', badge: 'Standard', hotelFactor: 1.0, foodFactor: 1.0 },
  { id: 'PEAK', label: 'Peak', badge: '+35%', hotelFactor: 1.35, foodFactor: 1.12 },
];

export const STAY_TIERS = ['Hostel / Dorm', 'Budget Hotel', '3★ Comfort', 'Luxury Resort'];
export const FOOD_TIERS = ['Dhaba & Street', 'Cafes & Meals', 'Fine Dining'];

export interface SmartBudgetBreakdown {
  matchedLabel: string;
  routeDistanceKm: number;
  transportTotal: number;
  stayPerNight: number;
  foodPerPersonDay: number;
  activitiesTotal: number;
  bufferPercent: number;
  totalCost: number;
  perPersonCost: number;
  summaryNote: string;
}

function haversineKm(lat1: number, lon1: number, lat2: number, lon2: number): number {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLon = ((lon2 - lon1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function roundClean(amount: number, currency: CurrencyCode): number {
  if (currency === 'USD' || currency === 'EUR') {
    return Math.max(5, Math.round(amount / 5) * 5);
  }
  return Math.max(50, Math.round(amount / 50) * 50);
}

function resolvePoint(query: string): { lat: number; lon: number; label: string } | undefined {
  const q = query.trim().toLowerCase();
  if (!q) return undefined;
  if (CURATED_CITY_COORDS[q]) return CURATED_CITY_COORDS[q];
  const cityKey = Object.keys(CURATED_CITY_COORDS).find((k) => k.includes(q) || q.includes(k));
  if (cityKey) return CURATED_CITY_COORDS[cityKey];
  const d = findDestinationMatch(query);
  if (d) return { lat: d.lat, lon: d.lon, label: d.name };
  return undefined;
}

export function computeSmartBudgetEstimate(params: {
  origin: string;
  destination: string;
  days: number;
  travelers: number;
  style: TravelStyleTier;
  transportMode: TransportPreference;
  currency: CurrencyCode;
  irctcClass: IrctcTrainClass;
  busCoachType: BusCoachType;
  season: TripSeasonTier;
  stayTierIdx?: number;
  foodTierIdx?: number;
}): SmartBudgetBreakdown {
  const safeDays = Math.min(365, Math.max(1, Math.round(params.days || 1)));
  const safeTravelers = Math.min(100, Math.max(1, Math.round(params.travelers || 1)));
  const matched = findDestinationMatch(params.destination);
  const originPt = resolvePoint(params.origin);
  const destPt = matched ? { lat: matched.lat, lon: matched.lon, label: matched.name } : resolvePoint(params.destination);

  const straightKm =
    originPt && destPt ? Math.max(40, Math.round(haversineKm(originPt.lat, originPt.lon, destPt.lat, destPt.lon))) : 420;
  const isMountain = matched?.category === 'Mountains' || matched?.category === 'Adventure';
  const roadKm = Math.round(straightKm * (isMountain ? 1.42 : 1.24));
  const railKm = Math.round(straightKm * 1.18);

  const hintNum = matched ? Number.parseInt(matched.budgetHint.replace(/[^\d]/g, ''), 10) || 8500 : 8500;
  const tierScale = Math.max(0.7, Math.min(2.1, hintNum / 9000));

  const baseHostel = Math.round(550 * tierScale);
  const baseBudgetHotel = Math.round(1450 * tierScale);
  const baseComfortHotel = Math.round(2700 * tierScale);
  const baseLuxuryHotel = Math.round(6200 * tierScale);
  const baseFoodLow = Math.round(350 * Math.min(1.4, tierScale));
  const baseFoodMid = Math.round(780 * Math.min(1.5, tierScale));
  const baseFoodFine = Math.round(1650 * Math.min(1.7, tierScale));

  const irctcRate = IRCTC_CLASSES.find((c) => c.id === params.irctcClass)?.perKm || 1.38;
  const busRate = BUS_COACHES.find((c) => c.id === params.busCoachType)?.perKm || 1.55;
  const seasonMeta = SEASON_TIERS.find((s) => s.id === params.season) || SEASON_TIERS[1];
  const styleMeta = TRAVEL_STYLE_TIERS.find((s) => s.id === params.style) || TRAVEL_STYLE_TIERS[1];

  let perPersonTransportInr = 0;
  if (params.transportMode === 'BIKE') {
    const bikes = Math.max(1, Math.ceil(safeTravelers / 2));
    const fuel = (roadKm * 2 * 102) / 36 + Math.max(0, safeDays - 2) * 400;
    perPersonTransportInr = (bikes * fuel) / safeTravelers;
  } else if (params.transportMode === 'CAR') {
    const cars = Math.max(1, Math.ceil(safeTravelers / 4));
    const fuel = (roadKm * 2 * 102) / 15 + roadKm * 2 * 1.4;
    perPersonTransportInr = (cars * fuel) / safeTravelers;
  } else if (params.transportMode === 'BUS') {
    perPersonTransportInr = Math.max(380, railKm * busRate) * 2;
  } else if (params.transportMode === 'TRAIN') {
    perPersonTransportInr = Math.max(280, railKm * irctcRate) * 2;
  } else {
    perPersonTransportInr = Math.max(3400, 2900 + straightKm * 4.2) * 2;
  }

  const roomsNeeded = Math.max(1, Math.ceil(safeTravelers / 2));
  const rawStayPerNight = (() => {
    if (params.stayTierIdx !== undefined) {
      const idx = Math.min(3, Math.max(0, params.stayTierIdx));
      const rates = [baseHostel, baseBudgetHotel, baseComfortHotel, baseLuxuryHotel];
      const units = idx === 0 ? safeTravelers : roomsNeeded;
      return rates[idx] * units * seasonMeta.hotelFactor;
    }
    const base =
      params.style === 'BACKPACKER'
        ? baseHostel * safeTravelers
        : params.style === 'BUDGET'
          ? baseBudgetHotel * roomsNeeded
          : params.style === 'COMFORT'
            ? baseComfortHotel * roomsNeeded
            : baseLuxuryHotel * roomsNeeded;
    return base * seasonMeta.hotelFactor;
  })();

  const rawFoodPerDay = (() => {
    if (params.foodTierIdx !== undefined) {
      const idx = Math.min(2, Math.max(0, params.foodTierIdx));
      return [baseFoodLow, baseFoodMid, baseFoodFine][idx] * seasonMeta.foodFactor;
    }
    const base =
      params.style === 'BACKPACKER'
        ? baseFoodLow
        : params.style === 'BUDGET'
          ? (baseFoodLow + baseFoodMid) * 0.54
          : params.style === 'COMFORT'
            ? baseFoodMid
            : baseFoodFine;
    return base * seasonMeta.foodFactor;
  })();

  const rawActivities = (isMountain ? 850 : 520) * safeDays * safeTravelers * styleMeta.multiplier;
  const bufferPercent = isMountain ? 10 : 5;
  const fx = params.currency === 'USD' ? 84 : params.currency === 'EUR' ? 91 : 1;

  const transportTotal = roundClean((perPersonTransportInr * safeTravelers) / fx, params.currency);
  const stayPerNight = roundClean(rawStayPerNight / fx, params.currency);
  const foodPerPersonDay = roundClean(rawFoodPerDay / fx, params.currency);
  const activitiesTotal = roundClean(rawActivities / fx, params.currency);
  const nights = Math.max(1, safeDays - 1);
  const subtotal = transportTotal + stayPerNight * nights + foodPerPersonDay * safeDays * safeTravelers + activitiesTotal;
  const totalCost = roundClean(subtotal * (1 + bufferPercent / 100), params.currency);
  const perPersonCost = roundClean(totalCost / safeTravelers, params.currency);

  const label = matched ? `${matched.name} (${matched.region})` : params.destination || 'India Roadtrip';
  const summaryNote = originPt && destPt
    ? `Estimated ${roadKm} km road route (${originPt.label} → ${destPt.label}) • ${seasonMeta.label} pricing`
    : `${params.transportMode} round-trip • ${seasonMeta.label} season index`;

  return {
    matchedLabel: label,
    routeDistanceKm: roadKm,
    transportTotal,
    stayPerNight,
    foodPerPersonDay,
    activitiesTotal,
    bufferPercent,
    totalCost,
    perPersonCost,
    summaryNote,
  };
}

export function getDestinationQuickTiers(destName: string) {
  const matched = findDestinationMatch(destName) || EXPLORE_DESTINATIONS[0];
  const hintNum = Number.parseInt(matched.budgetHint.replace(/[^\d]/g, ''), 10) || 8500;
  const s = Math.max(0.7, Math.min(2.1, hintNum / 9000));
  return {
    stay: [
      Math.round(550 * s),
      Math.round(1450 * s),
      Math.round(2700 * s),
      Math.round(6200 * s),
    ],
    food: [
      Math.round(350 * Math.min(1.4, s)),
      Math.round(780 * Math.min(1.5, s)),
      Math.round(1650 * Math.min(1.7, s)),
    ],
  };
}
