import { CoverKey } from '../types/traom';

export interface NearbyAttraction {
  name: string;
  tag: string;
  distance: string;
  description: string;
}

export interface ExploreDestination {
  id: string;
  name: string;
  region: string;
  category: 'Spiritual' | 'Mountains' | 'Coast' | 'Heritage' | 'Adventure' | 'Offbeat' | 'Wildlife';
  bestSeason: string;
  budgetHint: string;
  highlight: string;
  coverKey: CoverKey;
  wikiTitle: string;
  lat: number;
  lon: number;
  itinerary: string[];
  nearbyPlaces: NearbyAttraction[];
}

export const EXPLORE_CATEGORIES = [
  'All',
  'Spiritual',
  'Mountains',
  'Coast',
  'Heritage',
  'Adventure',
  'Offbeat',
  'Wildlife',
] as const;

export const CURATED_CITY_COORDS: Record<string, { lat: number; lon: number; label: string }> = {
  delhi: { lat: 28.6139, lon: 77.209, label: 'Delhi' },
  'new delhi': { lat: 28.6139, lon: 77.209, label: 'New Delhi' },
  noida: { lat: 28.5355, lon: 77.391, label: 'Noida' },
  gurugram: { lat: 28.4595, lon: 77.0266, label: 'Gurugram' },
  baraut: { lat: 29.0997, lon: 77.2606, label: 'Baraut' },
  meerut: { lat: 28.9845, lon: 77.7064, label: 'Meerut' },
  mumbai: { lat: 19.076, lon: 72.8777, label: 'Mumbai' },
  pune: { lat: 18.5204, lon: 73.8567, label: 'Pune' },
  bengaluru: { lat: 12.9716, lon: 77.5946, label: 'Bengaluru' },
  hyderabad: { lat: 17.385, lon: 78.4867, label: 'Hyderabad' },
  chennai: { lat: 13.0827, lon: 80.2707, label: 'Chennai' },
  kolkata: { lat: 22.5726, lon: 88.3639, label: 'Kolkata' },
  jaipur: { lat: 26.9124, lon: 75.7873, label: 'Jaipur' },
  lucknow: { lat: 26.8467, lon: 80.9462, label: 'Lucknow' },
  chandigarh: { lat: 30.7333, lon: 76.7794, label: 'Chandigarh' },
  ahmedabad: { lat: 23.0225, lon: 72.5714, label: 'Ahmedabad' },
  indore: { lat: 22.7196, lon: 75.8577, label: 'Indore' },
  dehradun: { lat: 30.3165, lon: 78.0322, label: 'Dehradun' },
  haridwar: { lat: 29.9457, lon: 78.1642, label: 'Haridwar' },
  rishikesh: { lat: 30.0869, lon: 78.2676, label: 'Rishikesh' },
  manali: { lat: 32.2432, lon: 77.1892, label: 'Manali' },
  goa: { lat: 15.2993, lon: 74.124, label: 'Goa' },
  udaipur: { lat: 24.5854, lon: 73.7125, label: 'Udaipur' },
  varanasi: { lat: 25.3176, lon: 82.9739, label: 'Varanasi' },
  amritsar: { lat: 31.634, lon: 74.8723, label: 'Amritsar' },
  leh: { lat: 34.1526, lon: 77.5771, label: 'Leh' },
  srinagar: { lat: 34.0837, lon: 74.7973, label: 'Srinagar' },
  shimla: { lat: 31.1048, lon: 77.1734, label: 'Shimla' },
  kochi: { lat: 9.9312, lon: 76.2673, label: 'Kochi' },
  munnar: { lat: 10.0889, lon: 77.0595, label: 'Munnar' },
  gangtok: { lat: 27.3389, lon: 88.6065, label: 'Gangtok' },
  darjeeling: { lat: 27.041, lon: 88.2663, label: 'Darjeeling' },
  shillong: { lat: 25.5788, lon: 91.8933, label: 'Shillong' },
  agra: { lat: 27.1767, lon: 78.0081, label: 'Agra' },
};

export const POPULAR_ORIGIN_CITIES = [
  'Delhi',
  'Mumbai',
  'Bengaluru',
  'Jaipur',
  'Lucknow',
  'Kolkata',
  'Pune',
  'Chandigarh',
];

function makeDest(
  id: string,
  name: string,
  region: string,
  category: ExploreDestination['category'],
  bestSeason: string,
  budgetHint: string,
  highlight: string,
  coverKey: CoverKey,
  wikiTitle: string,
  lat: number,
  lon: number,
  itinerary: string[] = [],
  nearbyPlaces: NearbyAttraction[] = [],
): ExploreDestination {
  const defaultNearby: NearbyAttraction[] =
    nearbyPlaces.length > 0
      ? nearbyPlaces
      : [
          { name: `${name.split(' ')[0]} Main Viewpoint`, tag: 'Scenic', distance: '3 km', description: `Iconic panoramic viewpoint overlooking ${region}.` },
          { name: 'Heritage Bazaar & Promenade', tag: 'Culture', distance: '2 km', description: 'Local crafts, evening chai spots, and regional street food.' },
          { name: 'Sunset Ridge Point', tag: 'Sunset', distance: '5 km', description: 'Quiet golden-hour lookout ideal for group photography.' },
          { name: 'Old Quarter Temple & Lanes', tag: 'Heritage', distance: '4 km', description: 'Timeless architecture and peaceful morning walks.' },
        ];
  const defaultItinerary =
    itinerary.length > 0
      ? itinerary
      : [
          `Day 1 • Golden Hour Arrival & Local Vibes: Check in smoothly, unwind over regional chai or coffee, and soak in sunset views along ${name}'s lively promenade and local lanes.`,
          `Day 2 • Signature Sightseeing & Scenic Trails: Begin fresh with morning light at ${defaultNearby[0].name}, break for an authentic local lunch nearby, then catch dramatic views around ${defaultNearby[1].name}.`,
          `Day 3 • Hidden Gems, Cafes & Culture: Explore ${defaultNearby[2].name} before peak crowds, browse artisan markets for keepsakes, and wrap up with a memorable crew dinner.`,
          `Day 4 • Morning Views & Smooth Departure: Enjoy a peaceful sunrise breakfast, one final viewpoint stop, and head back refreshed.`,
        ];
  return {
    id,
    name,
    region,
    category,
    bestSeason,
    budgetHint,
    highlight,
    coverKey,
    wikiTitle,
    lat,
    lon,
    itinerary: defaultItinerary,
    nearbyPlaces: defaultNearby,
  };
}

export const EXPLORE_DESTINATIONS: ExploreDestination[] = [
  // Spiritual
  makeDest(
    'haridwar', 'Haridwar Ganga Aarti', 'Uttarakhand', 'Spiritual', 'Oct – Apr', '₹5,500',
    'Sacred Har Ki Pauri ghats, evening Maha Ganga Aarti, Mansa Devi & Chandi Devi ropeways.',
    'hero', 'Haridwar', 29.9457, 78.1642,
    [
      'Day 1 • Relaxed Arrival & Ganga Aarti: Check into a ghat-side stay, enjoy hot jalebi & kachori in Bara Bazar, and sit at Har Ki Pauri by 5:30 PM for the serene Maha Ganga Aarti.',
      'Day 2 • Easy Ropeway Views: Take the Mansa Devi ropeway in cool morning air, rest afternoon, and visit Shantikunj gardens before sunset.',
      'Day 3 • Hill Shrine & Sacred Dip: Peaceful dawn dip at Brahma Kund, ropeway to Chandi Devi Temple atop Neel Parvat, lunch thali, and relaxed river walk.',
    ],
  ),
  makeDest(
    'varanasi', 'Varanasi Ghats', 'Uttar Pradesh', 'Spiritual', 'Nov – Mar', '₹7,000',
    'Dawn Ganges wooden boat rides, Dashashwamedh aarti, Kashi corridor & ancient kachori lanes.',
    'hero', 'Varanasi', 25.3176, 82.9739,
    [
      'Day 1 • Evening Boat & Aarti: Sip malaiyyo or kulhad chai, then watch Dashashwamedh Ghat Maha Aarti calmly from a wooden rowboat.',
      'Day 2 • Sunrise Walk & Sarnath Peace: Drift along 84 ghats at sunrise, then ride out to peaceful Sarnath Buddhist Stupa gardens.',
      'Day 3 • Slow Banaras Markets: Visit Kashi Vishwanath Corridor, taste Banarasi lassi, shop handloom silk, and catch sunset at Assi Ghat.',
    ],
  ),
  makeDest('ayodhya', 'Ayodhya Ram Janmabhoomi', 'Uttar Pradesh', 'Spiritual', 'Oct – Mar', '₹6,000', 'Grand Ram Mandir complex, Saryu river ghats evening lamps, and Hanumangarhi spires.', 'hero', 'Ayodhya', 26.7922, 82.1998),
  makeDest('mathura', 'Mathura & Vrindavan', 'Uttar Pradesh', 'Spiritual', 'Oct – Mar', '₹5,500', 'Prem Mandir illuminated marble courtyards, Banke Bihari lanes, and Yamuna Vishram Ghat.', 'hero', 'Vrindavan', 27.5806, 77.7006),
  makeDest('amritsar', 'Amritsar Golden Temple', 'Punjab', 'Spiritual', 'Oct – Mar', '₹6,500', 'Glowing Sri Harmandir Sahib sarovar, world’s largest langar, Jallianwala Bagh & Wagah parade.', 'hero', 'Golden_Temple', 31.62, 74.8765),
  makeDest('kedarnath', 'Kedarnath Dham', 'Uttarakhand', 'Spiritual', 'May – Oct', '₹11,500', 'High-altitude Himalayan Jyotirlinga, Gaurikund trek, and Mandakini valley snow peaks.', 'mountains', 'Kedarnath_Temple', 30.7346, 79.0669),
  makeDest('badrinath', 'Badrinath Dham & Mana', 'Uttarakhand', 'Spiritual', 'May – Nov', '₹10,500', 'Sacred Char Dham Vishal Badri shrine, Tapt Kund hot spring, and India’s first village Mana.', 'mountains', 'Badrinath_Temple', 30.7433, 79.4938),
  makeDest('pushkar', 'Pushkar Lake & Aravallis', 'Rajasthan', 'Spiritual', 'Oct – Mar', '₹6,500', '52 marble bathing ghats, Brahma Temple, camel dunes, and Savitri hill ropeway.', 'hero', 'Pushkar', 26.4897, 74.5511),
  makeDest('ujjain', 'Ujjain Mahakaleshwar', 'Madhya Pradesh', 'Spiritual', 'Oct – Mar', '₹6,500', 'Sacred Jyotirlinga corridor, Shipra river Ram Ghat lamps, and Kal Bhairav heritage.', 'hero', 'Ujjain', 23.1765, 75.7885),
  makeDest('somnath', 'Somnath & Dwarka Coast', 'Gujarat', 'Spiritual', 'Oct – Mar', '₹8,500', 'Arabian Sea shore Jyotirlinga temple waves, Bhalka Tirth, and Dwarkadhish spires.', 'coast', 'Somnath_temple', 20.888, 70.4013),
  makeDest('vaishnodevi', 'Vaishno Devi Katra', 'Jammu & Kashmir', 'Spiritual', 'All Year', '₹7,500', 'Sacred Trikuta Hills Bhawan yatra, Ardhkuwari cave, and Bhairon ropeway.', 'mountains', 'Vaishno_Devi', 33.0308, 74.949),
  makeDest('tirupati', 'Tirupati Balaji Tirumala', 'Andhra Pradesh', 'Spiritual', 'Sep – Mar', '₹8,500', 'Sacred Sri Venkateswara hilltop temple across seven hills and famed Tirupati laddu.', 'hero', 'Venkateswara_Temple,_Tirumala', 13.6833, 79.3474),
  makeDest('bodhgaya', 'Bodh Gaya Mahabodhi', 'Bihar', 'Spiritual', 'Oct – Mar', '₹6,500', 'UNESCO Bodhi tree courtyard, 80-ft Great Buddha statue, and serene global monasteries.', 'hero', 'Bodh_Gaya', 24.6961, 84.987),

  // Mountains
  makeDest(
    'manali', 'Manali & Solang', 'Himachal Pradesh', 'Mountains', 'Dec – Jun', '₹9,000',
    'Snowy Atal Tunnel gateway, Old Manali riverside pine cafes, and Solang valley meadows.',
    'mountains', 'Manali,_Himachal_Pradesh', 32.2432, 77.1892,
    [
      'Day 1 • Chill Old Manali Evening: Drop bags at a pine-view stay, stroll along Manalsu river, visit Hidimba Devi Temple, and unwind over live acoustic music at an Old Manali cafe.',
      'Day 2 • Solang & Atal Tunnel Pace: Leave post-breakfast for scenic Solang Valley meadows and drive through Atal Tunnel to Sissu waterfall.',
      'Day 3 • Slow Café & Hot Springs: Morning by Beas river, soak in Vashisht natural hot springs, browse Mall Road woollens, and enjoy a cozy mountain dinner.',
    ],
    [
      { name: 'Solang Valley', tag: 'Adventure', distance: '13 km', description: 'Snow slopes, ropeway rides, and panoramic alpine meadows.' },
      { name: 'Atal Tunnel & Sissu', tag: 'Scenic', distance: '40 km', description: 'High-altitude engineering marvel opening to Lahaul waterfalls.' },
      { name: 'Hidimba Devi Temple', tag: 'Heritage', distance: '2.5 km', description: 'Ancient wooden pagoda shrine nestled in towering deodar cedars.' },
      { name: 'Old Manali Cafes', tag: 'Food', distance: '2 km', description: 'Riverside cafes with trout, wood-fired pizza, and acoustic nights.' },
    ],
  ),
  makeDest(
    'leh', 'Leh & Nubra Valley', 'Ladakh', 'Mountains', 'Jun – Sep', '₹18,500',
    'Khardung La pass, Hunder silver sand dunes, and turquoise Pangong waters.',
    'mountains', 'Leh', 34.1526, 77.5771,
    [
      'Day 1 • Calm Acclimatization: Complete rest with warm butter tea, short sunset drive to Shanti Stupa, and quiet Leh market dinner.',
      'Day 2 • Monastery & Confluence Loop: Visit 12-storey Thiksey Monastery, Hall of Fame, and Indus–Zanskar Sangam viewpoint.',
      'Day 3 • Nubra Valley Silver Dunes: Drive over Khardung La to Diskit Monastery & sunset walk across Hunder white desert dunes.',
      'Day 4 • Turquoise Pangong Waters: Scenic Shayok river drive to Pangong Tso for peaceful lakeside stargazing overnight.',
    ],
  ),
  makeDest('spiti', 'Spiti Valley', 'Himachal Pradesh', 'Mountains', 'May – Oct', '₹14,000', 'High-altitude Key Gompa sunrise, Chicham sky bridge, and Chandratal camps.', 'mountains', 'Spiti_Valley', 32.2461, 78.0349),
  makeDest('srinagar', 'Srinagar & Dal Lake', 'Kashmir', 'Mountains', 'Apr – Nov', '₹14,500', 'Wooden shikara cruises, Chinar Mughal gardens, and sunset houseboat stays.', 'mountains', 'Srinagar', 34.0837, 74.7973),
  makeDest('gulmarg', 'Gulmarg Gondola', 'Kashmir', 'Mountains', 'Dec – Apr', '₹19,000', 'Powder ski slopes, Apharwat ridge cable car, and pine meadows.', 'mountains', 'Gulmarg', 34.0484, 74.3805),
  makeDest('kasol', 'Kasol & Tosh', 'Parvati Valley, HP', 'Mountains', 'Mar – Nov', '₹6,500', 'Chalal pine river trails, Manikaran hot springs, and wooden village balconies.', 'mountains', 'Kasol', 32.01, 77.315),
  makeDest('shimla', 'Shimla & Kufri Ridge', 'Himachal Pradesh', 'Mountains', 'Mar – Jun', '₹8,000', 'UNESCO Kalka–Shimla Toy Train curves, Mall Road promenade, and cedar Jakhoo trails.', 'mountains', 'Shimla', 31.1048, 77.1734),
  makeDest('mcleod', 'McLeod Ganj & Dharamshala', 'Himachal Pradesh', 'Mountains', 'Mar – Jun', '₹7,500', 'Tibetan monastery courtyards, Bhagsu falls cafe terraces, and Dhauladhar sunsets.', 'mountains', 'McLeod_Ganj', 32.2426, 76.3213),
  makeDest('tirthan', 'Tirthan Valley & Jibhi', 'Himachal Pradesh', 'Mountains', 'Mar – Jun', '₹8,000', 'Crystal trout streams, Chehni Kothi stone towers, and cozy treehouses.', 'mountains', 'Tirthan_River', 31.6377, 77.345),
  makeDest('nainital', 'Nainital & Bhimtal', 'Uttarakhand', 'Mountains', 'Mar – Jun', '₹7,500', 'Emerald lake boating, Snow View cable car, and peaceful Pangot bird forests.', 'mountains', 'Nainital', 29.3919, 79.4542),
  makeDest('mussoorie', 'Mussoorie & Landour', 'Uttarakhand', 'Mountains', 'Feb – Jun', '₹7,500', 'Quiet cedar Lal Tibba walks, heritage bakeries, and Camel’s Back sunsets.', 'mountains', 'Mussoorie', 30.4598, 78.0644),
  makeDest('chopta', 'Chopta & Tungnath', 'Uttarakhand', 'Mountains', 'Mar – Jun', '₹7,500', 'Bugyal alpine meadows and sunrise ridge views from Chandrashila peak.', 'mountains', 'Chopta', 30.4833, 79.2167),
  makeDest('auli', 'Auli Ski Bowl', 'Uttarakhand', 'Mountains', 'Dec – Mar', '₹11,500', 'Nanda Devi panoramic amphitheatre and Joshimath ropeway rides.', 'mountains', 'Auli', 30.528, 79.5675),
  makeDest('munnar', 'Munnar Tea Hills', 'Kerala', 'Mountains', 'Sep – Mar', '₹9,500', 'Rolling emerald tea plantations, Eravikulam sholas, and misty valleys.', 'mountains', 'Munnar', 10.0889, 77.0595),
  makeDest('coorg', 'Coorg Coffee Estates', 'Karnataka', 'Mountains', 'Oct – Mar', '₹8,500', 'Spice trails, Abbey Falls mist, and warm Kodava courtyard villas.', 'mountains', 'Kodagu_district', 12.3375, 75.8069),
  makeDest('ooty', 'Ooty & Coonoor', 'Tamil Nadu', 'Mountains', 'Oct – May', '₹8,500', 'Nilgiri blue Toy Train curves, Doddabetta mists, and botanical lakes.', 'mountains', 'Ooty', 11.4102, 76.695),
  makeDest('gangtok', 'Gangtok & Tsomgo', 'Sikkim', 'Mountains', 'Mar – Jun', '₹13,000', 'Cable car views over Kanchenjunga, glacial lakes, and Rumtek monastery.', 'mountains', 'Gangtok', 27.3389, 88.6065),
  makeDest('darjeeling', 'Darjeeling Ridge', 'West Bengal', 'Mountains', 'Mar – May', '₹9,500', 'Himalayan Toy Train heritage rides, Tiger Hill dawn, and single-estate tea.', 'mountains', 'Darjeeling', 27.041, 88.2663),
  makeDest('shillong', 'Shillong & Laitlum', 'Meghalaya', 'Mountains', 'Sep – May', '₹11,000', 'Laitlum canyon clouds, live music cafes, and Umiam lakefront.', 'mountains', 'Shillong', 25.5788, 91.8933),
  makeDest('lonavala', 'Lonavala & Karla Hills', 'Maharashtra', 'Mountains', 'Jul – Feb', '₹5,500', 'Monsoon Bhushi cascades, Tiger Point clouds, and Rajmachi ridges.', 'mountains', 'Lonavala', 18.7557, 73.4091),

  // Coast
  makeDest(
    'northgoa', 'North Goa Beaches', 'Goa', 'Coast', 'Nov – Mar', '₹10,500',
    'Chapora red sunset cliff, Vagator cafes, Arambol sweet lake & Fontainhas lanes.',
    'coast', 'Arambol', 15.6868, 73.7042,
    [
      'Day 1 • Fontainhas & Sunset Cliff: Wander Panjim’s pastel Latin Quarter lanes, then watch sunset from Chapora Fort cliffs above Vagator beach.',
      'Day 2 • Beach Hopping at Leisure: Brunch at an Assagao garden cafe, rent a scooter for Morjim & Ashwem swims, and evening live music in Arambol.',
      'Day 3 • Fort Aguada & Quiet Bay: Morning coffee overlooking Sinquerim sea, Fort Aguada sea breeze, seafood thali lunch, and night market walk.',
    ],
    [
      { name: 'Chapora Fort Cliff', tag: 'Sunset', distance: '8 km', description: 'Sweeping red-laterite cliff overlooking Vagator shoreline.' },
      { name: 'Fontainhas Latin Quarter', tag: 'Heritage', distance: '24 km', description: 'Portuguese pastel houses, art galleries, and Goan bakeries.' },
      { name: 'Arambol Sweet Lake', tag: 'Scenic', distance: '2 km', description: 'Freshwater lagoon nestled right beside the Arabian Sea.' },
      { name: 'Assagao Garden Cafes', tag: 'Food', distance: '9 km', description: 'Leafy heritage villas serving specialty coffee and global plates.' },
    ],
  ),
  makeDest('southgoa', 'South Goa Palolem & Cola', 'Goa', 'Coast', 'Nov – Mar', '₹11,000', 'Calm palm bays at Agonda & Palolem, emerald Cola lagoon, and Cabo de Rama.', 'coast', 'Palolem_Beach', 15.01, 74.0232),
  makeDest('gokarna', 'Gokarna Secret Coves', 'Karnataka Coast', 'Coast', 'Oct – Mar', '₹8,500', 'Cliffside beach trail linking Kudle, Om, Half Moon, and Paradise coves.', 'coast', 'Gokarna,_Karnataka', 14.5479, 74.3188),
  makeDest('varkala', 'Varkala Red Cliffs', 'Kerala Coast', 'Coast', 'Nov – Feb', '₹10,500', 'Laterite cliffside cafes, calm morning surf, and Munroe mangrove backwaters.', 'coast', 'Varkala', 8.7379, 76.7163),
  makeDest('alleppey', 'Alleppey Backwaters', 'Kerala', 'Coast', 'Sep – Mar', '₹11,000', 'Private kettuvallam houseboats and Marari sunset fishing shores.', 'coast', 'Alappuzha', 9.4981, 76.3388),
  makeDest('kochi', 'Fort Kochi Heritage', 'Kerala Coast', 'Coast', 'Oct – Mar', '₹8,500', 'Iconic Chinese fishing nets, Jew Town spice alleys, and seaside art cafes.', 'coast', 'Fort_Kochi', 9.9658, 76.2421),
  makeDest('pondicherry', 'Pondicherry White Town', 'Puducherry', 'Coast', 'Oct – Mar', '₹9,000', 'Mustard French villas, seafront Promenade walks, and Auroville peace.', 'coast', 'Pondicherry', 11.9416, 79.8083),
  makeDest('havelock', 'Havelock Swaraj Dweep', 'Andamans', 'Coast', 'Nov – Apr', '₹24,000', 'Radhanagar turquoise crescent beach and Elephant Beach coral reefs.', 'coast', 'Havelock_Island', 11.9761, 92.9876),
  makeDest('agatti', 'Agatti Coral Lagoon', 'Lakshadweep', 'Coast', 'Oct – May', '₹28,000', 'Electric-blue shallow coral lagoons, sea turtles, and kayak strips.', 'coast', 'Agatti_Island', 10.8588, 72.1945),
  makeDest('alibaug', 'Alibaug & Mandwa Coast', 'Maharashtra Coast', 'Coast', 'Oct – Mar', '₹6,000', 'Ro-Ro ferry escapes from Mumbai, Kolaba sea fort, and Kashid sands.', 'coast', 'Alibag', 18.6414, 72.8722),
  makeDest('puri', 'Puri & Konark Marine', 'Odisha Coast', 'Coast', 'Nov – Feb', '₹7,500', 'Golden blue-flag shoreline, Konark Sun Wheel, and Chilika dolphins.', 'coast', 'Puri', 19.8135, 85.8312),

  // Heritage
  makeDest(
    'udaipur', 'Udaipur City of Lakes', 'Rajasthan', 'Heritage', 'Oct – Mar', '₹11,000',
    'Pichola sunset boat cruises, haveli rooftops, and Sajjangarh hill sunsets.',
    'hero', 'Udaipur', 24.5854, 73.7125,
    [
      'Day 1 • Lakeside Rooftops & Pichola: Settle into a heritage haveli, relax with chai overlooking Pichola, and take a 5 PM sunset boat ride around Jag Mandir.',
      'Day 2 • Palace & Old City Leisure: Morning tour of City Palace, afternoon rest, then drive up to Sajjangarh Monsoon Palace for golden skyline views.',
      'Day 3 • Fateh Sagar & Craft Walk: Easy stroll along Fateh Sagar promenade, Bagore Ki Haveli cultural evening, and dal-baati-churma farewell dinner.',
    ],
  ),
  makeDest(
    'jaipur', 'Jaipur Pink City', 'Rajasthan', 'Heritage', 'Oct – Mar', '₹9,500',
    'Amer Mirror Palace, Hawa Mahal sunrise facades, and twinkling Nahargarh dusk.',
    'hero', 'Jaipur', 26.9124, 75.7873,
    [
      'Day 1 • Pink Facades & Bazaars: Morning tea facing Hawa Mahal, Jantar Mantar & City Palace visit, and evening lassi stroll at Johari Bazar.',
      'Day 2 • Amer Fort & Nahargarh Sunset: Sheesh Mahal & Panna Meena Kund stepwell, Jal Mahal photo stop, and golden sunset dinner atop Nahargarh Fort.',
      'Day 3 • Craft Gardens & Leisure: Morning coffee at Patrika Gate arches, block-printing studio visit, and unhurried departure.',
    ],
  ),
  makeDest('jaisalmer', 'Jaisalmer Sonar Qila', 'Rajasthan', 'Heritage', 'Nov – Feb', '₹10,500', 'Living golden sandstone fort, starlit Sam desert dunes, and Patwon Haveli.', 'hero', 'Jaisalmer', 26.9157, 70.9083),
  makeDest('jodhpur', 'Jodhpur Blue City', 'Rajasthan', 'Heritage', 'Oct – Mar', '₹9,500', 'Mehrangarh cliff fort overlooking indigo alleys, Toorji stepwell & Mirchi bada.', 'hero', 'Jodhpur', 26.2389, 73.0243),
  makeDest('agra', 'Agra Taj & Fatehpur Sikri', 'Uttar Pradesh', 'Heritage', 'Oct – Mar', '₹6,500', 'Sunrise Taj Mahal marble aura, Mehtab Bagh sunset, and Agra Red Fort.', 'hero', 'Agra', 27.1751, 78.0421),
  makeDest('hampi', 'Hampi Boulders', 'Karnataka', 'Heritage', 'Oct – Feb', '₹6,500', 'Vijayanagara stone chariots, Tungabhadra coracles, and Matanga sunsets.', 'hero', 'Hampi', 15.335, 76.46),
  makeDest('mysore', 'Mysuru Palace', 'Karnataka', 'Heritage', 'Oct – Feb', '₹7,500', 'Sunday illuminated Amba Vilas courtyard, Chamundi hill & Devaraja market.', 'hero', 'Mysore', 12.2958, 76.6394),
  makeDest('hyderabad', 'Hyderabad Charminar & Golconda', 'Telangana', 'Heritage', 'Oct – Mar', '₹8,500', 'Acoustic Golconda citadel, glowing Charminar twilight & Irani chai bazaars.', 'hero', 'Charminar', 17.3616, 78.4747),
  makeDest('kutch', 'Rann of Kutch Salt Desert', 'Gujarat', 'Heritage', 'Nov – Feb', '₹12,500', 'Endless white salt crust under full-moon skies and Dhordo artisan tents.', 'hero', 'Rann_of_Kutch', 23.7337, 69.8597),
  makeDest('ajanta', 'Ajanta & Ellora Caves', 'Maharashtra', 'Heritage', 'Oct – Mar', '₹8,500', 'Monolithic Kailasa rock-cut temple and millennia-old Buddhist frescoes.', 'hero', 'Ellora_Caves', 20.0268, 75.178),
  makeDest('mumbai', 'Mumbai Marine Drive & Bandra', 'Maharashtra', 'Heritage', 'Nov – Feb', '₹10,500', 'Gateway of India ferries, Marine Drive sea breeze, Colaba cafes & Bandra seafront.', 'coast', 'Marine_Drive,_Mumbai', 18.943, 72.8235),

  // Adventure
  makeDest('rishikesh', 'Rishikesh Ganga Adventure', 'Uttarakhand', 'Adventure', 'Sep – Jun', '₹6,000', 'Grade-III Ganga river rafting, Tapovan riverside cafes & Triveni evenings.', 'mountains', 'Rishikesh', 30.0869, 78.2676),
  makeDest('bir', 'Bir Billing Paragliding', 'Himachal Pradesh', 'Adventure', 'Oct – May', '₹8,500', 'World-famous thermal tandem paragliding takeoff & Tibetan sunset cafes.', 'mountains', 'Bir,_Himachal_Pradesh', 32.0439, 76.7219),
  makeDest('cherrapunji', 'Cherrapunji & Living Bridges', 'Meghalaya', 'Adventure', 'Oct – Apr', '₹11,500', 'Double-decker living root bridges, Nohkalikai plunge falls & misty caves.', 'mountains', 'Cherrapunji', 25.2702, 91.7323),
  makeDest('kedarkantha', 'Kedarkantha Winter Peak', 'Uttarakhand', 'Adventure', 'Dec – Apr', '₹9,000', 'Pine forest snow trek with Juda Ka Talab frozen lake camp.', 'mountains', 'Kedarkantha', 31.0232, 78.1721),
  makeDest('hampta', 'Hampta Pass Crossover', 'Himachal Pradesh', 'Adventure', 'Jun – Sep', '₹9,500', 'Lush Kullu meadows crossing dramatically into arid Lahaul valley.', 'mountains', 'Hampta_Pass', 32.2572, 77.3676),
  makeDest('vof', 'Valley of Flowers', 'Uttarakhand', 'Adventure', 'Jul – Sep', '₹11,500', 'UNESCO alpine wildflower valley trail paired with Hemkund Sahib.', 'mountains', 'Valley_of_Flowers_National_Park', 30.728, 79.6053),
  makeDest('pangong', 'Pangong Overland Convoy', 'Ladakh', 'Adventure', 'Jun – Sep', '₹19,500', 'Chang La mountain drive to colour-shifting 4,350 m Himalayan lake.', 'mountains', 'Pangong_Tso', 33.7595, 78.6674),
  makeDest('wayanad', 'Wayanad Mist Peaks', 'Kerala', 'Adventure', 'Sep – Mar', '₹8,500', 'Chembra heart-lake trail, Edakkal prehistoric caves & bamboo rafts.', 'mountains', 'Wayanad_district', 11.6854, 76.132),

  // Offbeat
  makeDest('mawlynnong', 'Mawlynnong & Dawki River', 'Meghalaya', 'Offbeat', 'Oct – Apr', '₹10,500', 'Crystal-clear Umngot river floating boats & bamboo canopy skywalks.', 'coast', 'Dawki', 25.1846, 92.0209),
  makeDest('ziro', 'Ziro Pine Valley', 'Arunachal Pradesh', 'Offbeat', 'Sep – Nov', '₹16,000', 'Misty bamboo villages, terraced paddy farms & Apatani heritage.', 'hero', 'Ziro,_India', 27.5449, 93.8196),
  makeDest('majuli', 'Majuli River Island', 'Assam', 'Offbeat', 'Nov – Mar', '₹11,000', 'World’s largest river island ferry, satra monasteries & mask crafts.', 'hero', 'Majuli', 26.95, 94.1667),
  makeDest('gandikota', 'Gandikota Red Canyon', 'Andhra Pradesh', 'Offbeat', 'Oct – Feb', '₹5,500', 'Pennar river red sandstone gorge & Belum stalactite caves.', 'hero', 'Gandikota', 14.8152, 78.2856),
  makeDest('dholavira', 'Dholavira Road to Heaven', 'Kutch, Gujarat', 'Offbeat', 'Nov – Feb', '₹9,500', '4,500-year-old Harappan city along surreal salt-flat causeway.', 'hero', 'Dholavira', 23.8866, 70.2121),
  makeDest('shoja', 'Shoja & Jalori Pass', 'Seraj Valley, HP', 'Offbeat', 'Mar – Jun', '₹7,500', 'Serolsar forest lake walk & 360° Raghupur ridge meadow camps.', 'mountains', 'Jalori_Pass', 31.5364, 77.3728),
  makeDest('kausani', 'Kausani Tea Terraces', 'Uttarakhand', 'Offbeat', 'Mar – Jun', '₹7,000', 'Slow village homestays facing 300 km of Panchachuli snow peaks.', 'mountains', 'Kausani', 29.8427, 79.6033),

  // Wildlife
  makeDest('corbett', 'Jim Corbett Safari', 'Uttarakhand', 'Wildlife', 'Nov – Jun', '₹9,500', 'Dhikala grasslands, Ramganga riverside jungle lodges & Bengal tiger trails.', 'mountains', 'Jim_Corbett_National_Park', 29.53, 78.7747),
  makeDest('ranthambore', 'Ranthambore Tiger Fort', 'Rajasthan', 'Wildlife', 'Oct – Jun', '₹12,000', 'Ancient lake-ringed fort ruins framing royal Bengal tiger safaris.', 'hero', 'Ranthambore_National_Park', 26.0173, 76.5026),
  makeDest('kaziranga', 'Kaziranga Rhino Grasslands', 'Assam', 'Wildlife', 'Nov – Apr', '₹13,500', 'UNESCO one-horned rhino grasslands, wild elephants & Brahmaputra mist.', 'mountains', 'Kaziranga_National_Park', 26.5775, 93.1711),
  makeDest('gir', 'Gir Asiatic Lion Forest', 'Gujarat', 'Wildlife', 'Dec – Jun', '₹10,500', 'Only wild home of Asiatic lions amidst dry teak forest & reservoirs.', 'hero', 'Gir_National_Park', 21.1243, 70.8242),
  makeDest('sundarbans', 'Sundarbans Mangrove Delta', 'West Bengal', 'Wildlife', 'Nov – Mar', '₹9,000', 'Boat safaris gliding through silent tidal creeks & emerald mangroves.', 'coast', 'Sundarbans_National_Park', 21.9497, 89.1833),
  makeDest('kabini', 'Kabini & Nagarhole', 'Karnataka', 'Wildlife', 'Oct – May', '₹14,000', 'Backwater elephant herds, forest lodges & famed black leopard trails.', 'mountains', 'Nagarhole_National_Park', 12.0314, 76.1207),
];

export function findDestinationMatch(query: string): ExploreDestination | undefined {
  const q = query.trim().toLowerCase();
  if (!q) return undefined;
  return (
    EXPLORE_DESTINATIONS.find((d) => d.name.toLowerCase() === q) ||
    EXPLORE_DESTINATIONS.find((d) => d.id === q) ||
    EXPLORE_DESTINATIONS.find((d) => d.name.toLowerCase().includes(q) || q.includes(d.name.toLowerCase().split(' ')[0])) ||
    EXPLORE_DESTINATIONS.find((d) => d.region.toLowerCase().includes(q))
  );
}
