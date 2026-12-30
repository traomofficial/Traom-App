package com.example.ui.screens

enum class StationType(val badgeLabel: String) {
  RAILWAY("Railway Station"),
  BUS("Bus Station / ISBT"),
}

data class TransitStation(
  val id: String,
  val name: String,
  val code: String,
  val city: String,
  val state: String,
  val type: StationType,
  val lat: Double,
  val lon: Double,
  val aliases: List<String> = emptyList(),
) {
  val searchDisplayLabel: String
    get() = if (type == StationType.RAILWAY) "$name ($code)" else "$name, $city"
}

object TransitStationDirectory {
  private fun rail(
    code: String,
    name: String,
    city: String,
    state: String,
    lat: Double,
    lon: Double,
    aliases: List<String> = emptyList(),
  ) =
    TransitStation(
      id = "rail_${code.lowercase()}",
      name = name,
      code = code,
      city = city,
      state = state,
      type = StationType.RAILWAY,
      lat = lat,
      lon = lon,
      aliases = aliases,
    )

  private fun bus(
    id: String,
    name: String,
    city: String,
    state: String,
    lat: Double,
    lon: Double,
    code: String = "BUS",
    aliases: List<String> = emptyList(),
  ) =
    TransitStation(
      id = "bus_$id",
      name = name,
      code = code,
      city = city,
      state = state,
      type = StationType.BUS,
      lat = lat,
      lon = lon,
      aliases = aliases,
    )

  val ALL_STATIONS: List<TransitStation> =
    listOf(
      // --- North & Delhi NCR / Western UP / Uttarakhand Railway Stations ---
      rail("NDLS", "New Delhi Railway Station", "Delhi", "Delhi", 28.6429, 77.2191, listOf("new delhi")),
      rail("DLI", "Old Delhi Junction", "Delhi", "Delhi", 28.6619, 77.2280, listOf("delhi jn", "purani dilli")),
      rail("NZM", "Hazrat Nizamuddin", "Delhi", "Delhi", 28.5880, 77.2535, listOf("nizamuddin")),
      rail("ANVT", "Anand Vihar Terminal", "Delhi", "Delhi", 28.6502, 77.3152, listOf("anand vihar")),
      rail("DEE", "Delhi Sarai Rohilla", "Delhi", "Delhi", 28.6620, 77.1816, listOf("sarai rohilla")),
      rail("DEC", "Delhi Cantt", "Delhi", "Delhi", 28.6095, 77.1315),
      rail("GZB", "Ghaziabad Junction", "Ghaziabad", "Uttar Pradesh", 28.6531, 77.4293),
      rail("FDB", "Faridabad", "Faridabad", "Haryana", 28.4146, 77.3125),
      rail("GGN", "Gurgaon Railway Station", "Gurugram", "Haryana", 28.4893, 77.0117, listOf("gurugram")),
      rail("BTU", "Baraut Railway Station", "Baraut", "Uttar Pradesh", 29.1018, 77.2660, listOf("baraut")),
      rail("BPM", "Baghpat Road", "Baghpat", "Uttar Pradesh", 28.9438, 77.2320, listOf("baghpat")),
      rail("SMQL", "Shamli Railway Station", "Shamli", "Uttar Pradesh", 29.4508, 77.3135),
      rail("MTC", "Meerut City Junction", "Meerut", "Uttar Pradesh", 28.9728, 77.6746),
      rail("MUT", "Meerut Cantt", "Meerut", "Uttar Pradesh", 29.0138, 77.6694),
      rail("MOZ", "Muzaffarnagar", "Muzaffarnagar", "Uttar Pradesh", 29.4712, 77.7024),
      rail("SRE", "Saharanpur Junction", "Saharanpur", "Uttar Pradesh", 29.9617, 77.5477),
      rail("RK", "Roorkee Railway Station", "Roorkee", "Uttarakhand", 29.8594, 77.8780),
      rail("HW", "Haridwar Junction", "Haridwar", "Uttarakhand", 29.9479, 78.1558),
      rail("YNRK", "Yog Nagari Rishikesh", "Rishikesh", "Uttarakhand", 30.1070, 78.2882, listOf("rishikesh")),
      rail("DDN", "Dehradun Terminal", "Dehradun", "Uttarakhand", 30.3144, 78.0333, listOf("mussoorie railhead")),
      rail("KGM", "Kathgodam Railway Station", "Haldwani / Nainital", "Uttarakhand", 29.2610, 79.5480, listOf("nainital railhead")),
      rail("HDW", "Haldwani Railway Station", "Haldwani", "Uttarakhand", 29.2183, 79.5130),
      rail("RMR", "Ramnagar Railway Station", "Jim Corbett", "Uttarakhand", 29.3924, 79.1265, listOf("corbett")),
      rail("MB", "Moradabad Junction", "Moradabad", "Uttar Pradesh", 28.8325, 78.7747),
      rail("BE", "Bareilly Junction", "Bareilly", "Uttar Pradesh", 28.3484, 79.4090),
      rail("ALJN", "Aligarh Junction", "Aligarh", "Uttar Pradesh", 27.8935, 78.0750),
      rail("MTJ", "Mathura Junction", "Mathura", "Uttar Pradesh", 27.4793, 77.6743, listOf("vrindavan")),
      rail("AGC", "Agra Cantt", "Agra", "Uttar Pradesh", 27.1578, 77.9896, listOf("taj mahal")),
      rail("AF", "Agra Fort", "Agra", "Uttar Pradesh", 27.1817, 78.0156),
      rail("TDL", "Tundla Junction", "Tundla / Agra", "Uttar Pradesh", 27.2116, 78.2345),
      rail("CNB", "Kanpur Central", "Kanpur", "Uttar Pradesh", 26.4538, 80.3511),
      rail("LKO", "Lucknow Charbagh NR", "Lucknow", "Uttar Pradesh", 26.8318, 80.9191, listOf("charbagh")),
      rail("LJN", "Lucknow Junction NER", "Lucknow", "Uttar Pradesh", 26.8315, 80.9206),
      rail("AY", "Ayodhya Dham Junction", "Ayodhya", "Uttar Pradesh", 26.7949, 82.2016, listOf("ram mandir")),
      rail("AYC", "Ayodhya Cantt", "Ayodhya", "Uttar Pradesh", 26.7745, 82.1380),
      rail("PRYJ", "Prayagraj Junction", "Prayagraj", "Uttar Pradesh", 25.4448, 81.8258, listOf("allahabad")),
      rail("BSB", "Varanasi Junction", "Varanasi", "Uttar Pradesh", 25.3270, 82.9866, listOf("kashi", "banaras", "cantt")),
      rail("BSBS", "Banaras (Manduadih)", "Varanasi", "Uttar Pradesh", 25.3075, 82.9685),
      rail("DDU", "Pt DD Upadhyaya Jn", "Mughalsarai / Varanasi", "Uttar Pradesh", 25.2806, 83.1190),
      rail("GKP", "Gorakhpur Junction", "Gorakhpur", "Uttar Pradesh", 26.7606, 83.3818),
      rail("VGLJ", "VGL Jhansi Junction", "Jhansi", "Uttar Pradesh", 25.4399, 78.5556, listOf("orchha")),

      // --- Punjab, Haryana, Himachal & Jammu/Kashmir Railway Stations ---
      rail("SNP", "Sonipat Junction", "Sonipat", "Haryana", 28.9931, 77.0151),
      rail("PNP", "Panipat Junction", "Panipat", "Haryana", 29.3917, 76.9683),
      rail("KUN", "Karnal Railway Station", "Karnal", "Haryana", 29.6873, 76.9791),
      rail("KKDE", "Kurukshetra Junction", "Kurukshetra", "Haryana", 29.9695, 76.8511),
      rail("UMB", "Ambala Cantt Junction", "Ambala", "Haryana", 30.3358, 76.8278),
      rail("ROK", "Rohtak Junction", "Rohtak", "Haryana", 28.8980, 76.5784),
      rail("HSR", "Hisar Junction", "Hisar", "Haryana", 29.1520, 75.7240),
      rail("CDG", "Chandigarh Junction", "Chandigarh", "Chandigarh", 30.7016, 76.8213, listOf("manali railhead")),
      rail("KLK", "Kalka Railway Station", "Kalka", "Haryana", 30.8380, 76.9380, listOf("shimla toy train")),
      rail("SML", "Shimla Heritage Station", "Shimla", "Himachal Pradesh", 31.1041, 77.1578),
      rail("LDH", "Ludhiana Junction", "Ludhiana", "Punjab", 30.9120, 75.8485),
      rail("JUC", "Jalandhar City", "Jalandhar", "Punjab", 31.3266, 75.5880),
      rail("ASR", "Amritsar Junction", "Amritsar", "Punjab", 31.6331, 74.8673),
      rail("PTA", "Patiala Railway Station", "Patiala", "Punjab", 30.3398, 76.4043),
      rail("BTI", "Bathinda Junction", "Bathinda", "Punjab", 30.2130, 74.9370),
      rail("PTKC", "Pathankot Cantt", "Pathankot", "Punjab", 32.2564, 75.6416),
      rail("PTK", "Pathankot Junction", "Pathankot", "Punjab", 32.2683, 75.6500, listOf("dalhousie railhead", "dharamshala")),
      rail("JAT", "Jammu Tawi", "Jammu", "Jammu & Kashmir", 32.7070, 74.8806, listOf("srinagar railhead", "leh railhead")),
      rail("SVDK", "SMVD Katra", "Katra / Vaishno Devi", "Jammu & Kashmir", 32.9906, 74.9482),
      rail("UHP", "MCTM Udhampur", "Udhampur", "Jammu & Kashmir", 32.9120, 75.1580),
      rail("SINA", "Srinagar Railway Station", "Srinagar", "Jammu & Kashmir", 34.0410, 74.8125),

      // --- Rajasthan & Gujarat Railway Stations ---
      rail("JP", "Jaipur Junction", "Jaipur", "Rajasthan", 26.9196, 75.7880),
      rail("GJP", "Gandhinagar Jaipur", "Jaipur", "Rajasthan", 26.8744, 75.7980),
      rail("AII", "Ajmer Junction", "Ajmer", "Rajasthan", 26.4563, 74.6378, listOf("pushkar")),
      rail("UDZ", "Udaipur City", "Udaipur", "Rajasthan", 24.5689, 73.7003),
      rail("JU", "Jodhpur Junction", "Jodhpur", "Rajasthan", 26.2837, 73.0218),
      rail("JSM", "Jaisalmer Railway Station", "Jaisalmer", "Rajasthan", 26.9136, 70.9277),
      rail("BKN", "Bikaner Junction", "Bikaner", "Rajasthan", 28.0193, 73.3183),
      rail("KOTA", "Kota Junction", "Kota", "Rajasthan", 25.2233, 75.8810),
      rail("SWM", "Sawai Madhopur", "Sawai Madhopur", "Rajasthan", 26.0176, 76.3536, listOf("ranthambore")),
      rail("COR", "Chittorgarh Junction", "Chittorgarh", "Rajasthan", 24.8726, 74.6238),
      rail("ABR", "Abu Road", "Mount Abu", "Rajasthan", 24.4773, 72.7793),
      rail("AWR", "Alwar Junction", "Alwar", "Rajasthan", 27.5546, 76.6258),
      rail("BTE", "Bharatpur Junction", "Bharatpur", "Rajasthan", 27.2345, 77.4950),
      rail("ADI", "Ahmedabad Jn (Kalupur)", "Ahmedabad", "Gujarat", 23.0268, 72.6010),
      rail("SBIB", "Sabarmati Junction", "Ahmedabad", "Gujarat", 23.0760, 72.5877),
      rail("BRC", "Vadodara Junction", "Vadodara", "Gujarat", 22.3106, 73.1806),
      rail("ST", "Surat Railway Station", "Surat", "Gujarat", 21.2055, 72.8408),
      rail("RJT", "Rajkot Junction", "Rajkot", "Gujarat", 22.3025, 70.8114),
      rail("JAM", "Jamnagar", "Jamnagar", "Gujarat", 22.4872, 70.0754),
      rail("DWK", "Dwarka Railway Station", "Dwarka", "Gujarat", 22.2442, 68.9794),
      rail("SMNH", "Somnath Railway Station", "Somnath / Veraval", "Gujarat", 20.8920, 70.4024),
      rail("VRL", "Veraval Junction", "Veraval", "Gujarat", 20.9101, 70.3694),
      rail("BHUJ", "Bhuj Railway Station", "Bhuj / Kutch", "Gujarat", 23.2597, 69.6901),
      rail("EKNR", "Ekta Nagar (Kevadia)", "Statue of Unity", "Gujarat", 21.8693, 73.7024),
      rail("VAPI", "Vapi Railway Station", "Vapi / Daman", "Gujarat", 20.3718, 72.9056),

      // --- Central India (MP & Chhattisgarh) ---
      rail("BPL", "Bhopal Junction", "Bhopal", "Madhya Pradesh", 23.2683, 77.4136, listOf("sanchi")),
      rail("RKMP", "Rani Kamalapati (Habibganj)", "Bhopal", "Madhya Pradesh", 23.2292, 77.4390),
      rail("UJN", "Ujjain Junction", "Ujjain", "Madhya Pradesh", 23.1782, 75.7791, listOf("mahakaleshwar")),
      rail("INDB", "Indore Junction", "Indore", "Madhya Pradesh", 22.7176, 75.8696),
      rail("GWL", "Gwalior Junction", "Gwalior", "Madhya Pradesh", 26.2145, 78.1792),
      rail("JBP", "Jabalpur Junction", "Jabalpur", "Madhya Pradesh", 23.1656, 79.9498),
      rail("KURJ", "Khajuraho Junction", "Khajuraho", "Madhya Pradesh", 24.8056, 79.9367),
      rail("PPI", "Pipariya", "Pipariya / Pachmarhi", "Madhya Pradesh", 22.7623, 78.3522),
      rail("R", "Raipur Junction", "Raipur", "Chhattisgarh", 21.2571, 81.6299),
      rail("BSP", "Bilaspur Junction", "Bilaspur", "Chhattisgarh", 22.0736, 82.1649),

      // --- Maharashtra & Goa Railway Stations ---
      rail("CSMT", "Mumbai CSMT", "Mumbai", "Maharashtra", 18.9398, 72.8355, listOf("cst", "victoria terminus")),
      rail("MMCT", "Mumbai Central", "Mumbai", "Maharashtra", 18.9696, 72.8193),
      rail("LTT", "Lokmanya Tilak Terminus", "Mumbai", "Maharashtra", 19.0700, 72.8919, listOf("kurla")),
      rail("BDTS", "Bandra Terminus", "Mumbai", "Maharashtra", 19.0628, 72.8408),
      rail("DR", "Dadar Terminus", "Mumbai", "Maharashtra", 19.0178, 72.8432),
      rail("THN", "Thane Railway Station", "Thane", "Maharashtra", 19.1860, 72.9759, listOf("tna")),
      rail("KYN", "Kalyan Junction", "Kalyan", "Maharashtra", 19.2356, 73.1304),
      rail("PNVL", "Panvel Junction", "Navi Mumbai", "Maharashtra", 18.9901, 73.1205),
      rail("PUNE", "Pune Junction", "Pune", "Maharashtra", 18.5289, 73.8745),
      rail("LNL", "Lonavala Railway Station", "Lonavala", "Maharashtra", 18.7495, 73.4090),
      rail("NK", "Nashik Road", "Nashik", "Maharashtra", 19.9510, 73.8424),
      rail("AWB", "Aurangabad (Chhatrapati Sambhajinagar)", "Aurangabad", "Maharashtra", 19.8608, 75.3119, listOf("ajanta", "ellora")),
      rail("NGP", "Nagpur Junction", "Nagpur", "Maharashtra", 21.1517, 79.0886),
      rail("SUR", "Solapur", "Solapur", "Maharashtra", 17.6693, 75.8965),
      rail("KOP", "CSMT Kolhapur", "Kolhapur", "Maharashtra", 16.7016, 74.2385),
      rail("RN", "Ratnagiri", "Ratnagiri", "Maharashtra", 16.9888, 73.3464),
      rail("THVM", "Thivim Railway Station", "North Goa", "Goa", 15.6194, 73.8295),
      rail("KRMI", "Karmali (Old Goa)", "Panaji / Goa", "Goa", 15.4926, 73.9277),
      rail("MAO", "Madgaon Junction", "South Goa", "Goa", 15.2683, 73.9723, listOf("margao")),
      rail("VSG", "Vasco-da-Gama", "Goa", "Goa", 15.3988, 73.8165),

      // --- East & North-East India Railway Stations ---
      rail("PNBE", "Patna Junction", "Patna", "Bihar", 25.6030, 85.1376),
      rail("DNR", "Danapur", "Patna", "Bihar", 25.5818, 85.0439),
      rail("GAYA", "Gaya Junction", "Gaya / Bodh Gaya", "Bihar", 24.8037, 84.9996),
      rail("MFP", "Muzaffarpur Junction", "Muzaffarpur", "Bihar", 26.1243, 85.3792),
      rail("RNC", "Ranchi Junction", "Ranchi", "Jharkhand", 23.3504, 85.3347),
      rail("TATA", "Tatanagar Junction", "Jamshedpur", "Jharkhand", 22.7717, 86.1887),
      rail("DHN", "Dhanbad Junction", "Dhanbad", "Jharkhand", 23.7916, 86.4285),
      rail("HWH", "Howrah Junction", "Kolkata", "West Bengal", 22.5839, 88.3426),
      rail("SDAH", "Sealdah", "Kolkata", "West Bengal", 22.5673, 88.3702),
      rail("KOAA", "Kolkata Chitpur", "Kolkata", "West Bengal", 22.6016, 88.3840),
      rail("NJP", "New Jalpaiguri Junction", "Siliguri", "West Bengal", 26.6836, 88.4437, listOf("gangtok railhead", "darjeeling")),
      rail("DJ", "Darjeeling Himalayan Railway", "Darjeeling", "West Bengal", 27.0410, 88.2636),
      rail("BBS", "Bhubaneswar", "Bhubaneswar", "Odisha", 20.2665, 85.8436),
      rail("PURI", "Puri Railway Station", "Puri", "Odisha", 19.8075, 85.8378),
      rail("VSKP", "Visakhapatnam Junction", "Visakhapatnam", "Andhra Pradesh", 17.7219, 83.2896, listOf("vizag")),
      rail("GHY", "Guwahati Railway Station", "Guwahati", "Assam", 26.1820, 91.7510, listOf("shillong railhead")),
      rail("DBRG", "Dibrugarh", "Dibrugarh", "Assam", 27.4793, 94.9383),
      rail("NHLN", "Naharlagun", "Itanagar / Ziro", "Arunachal Pradesh", 27.1010, 93.6940),
      rail("AGTL", "Agartala", "Agartala", "Tripura", 23.7949, 91.2810),

      // --- South India Railway Stations ---
      rail("SBC", "KSR Bengaluru City", "Bengaluru", "Karnataka", 12.9781, 77.5697, listOf("bangalore")),
      rail("YPR", "Yesvantpur Junction", "Bengaluru", "Karnataka", 13.0238, 77.5504),
      rail("SMVB", "SMVT Bengaluru", "Bengaluru", "Karnataka", 12.9990, 77.6512),
      rail("MYS", "Mysuru Junction", "Mysuru", "Karnataka", 12.3150, 76.6450, listOf("mysore", "coorg")),
      rail("UBL", "SSS Hubballi Junction", "Hubballi", "Karnataka", 15.3444, 75.1506),
      rail("MAQ", "Mangaluru Central", "Mangaluru", "Karnataka", 12.8644, 74.8414),
      rail("HPT", "Hosapete Junction", "Hampi", "Karnataka", 15.2667, 76.3849),
      rail("KAWR", "Karwar Railway Station", "Karwar", "Karnataka", 14.8016, 74.1610),
      rail("GOK", "Gokarna Road", "Gokarna", "Karnataka", 14.5446, 74.3822),
      rail("SC", "Secunderabad Junction", "Hyderabad", "Telangana", 17.4344, 78.5013),
      rail("HYB", "Hyderabad Deccan (Nampally)", "Hyderabad", "Telangana", 17.3924, 78.4675),
      rail("KCG", "Kacheguda", "Hyderabad", "Telangana", 17.3886, 78.4979),
      rail("BZA", "Vijayawada Junction", "Vijayawada", "Andhra Pradesh", 16.5186, 80.6197),
      rail("TPTY", "Tirupati Railway Station", "Tirupati", "Andhra Pradesh", 13.6285, 79.4203),
      rail("MAS", "MGR Chennai Central", "Chennai", "Tamil Nadu", 13.0825, 80.2755),
      rail("MS", "Chennai Egmore", "Chennai", "Tamil Nadu", 13.0777, 80.2610),
      rail("CBE", "Coimbatore Junction", "Coimbatore", "Tamil Nadu", 10.9974, 76.9665, listOf("ooty")),
      rail("MDU", "Madurai Junction", "Madurai", "Tamil Nadu", 9.9195, 78.1112),
      rail("TPJ", "Tiruchirappalli Junction", "Trichy", "Tamil Nadu", 10.7937, 78.6852),
      rail("RMM", "Rameswaram", "Rameswaram", "Tamil Nadu", 9.2833, 79.3106),
      rail("CAPE", "Kanyakumari", "Kanyakumari", "Tamil Nadu", 8.0844, 77.5476),
      rail("PDY", "Puducherry", "Pondicherry", "Puducherry", 11.9265, 79.8260),
      rail("KQN", "Kodai Road", "Kodaikanal Road", "Tamil Nadu", 10.1810, 77.9340),
      rail("TVC", "Thiruvananthapuram Central", "Trivandrum / Kovalam", "Kerala", 8.4867, 76.9522),
      rail("ERS", "Ernakulam Junction", "Kochi", "Kerala", 9.9691, 76.2912),
      rail("AWY", "Aluva Railway Station", "Kochi / Munnar", "Kerala", 10.1076, 76.3516),
      rail("ALLP", "Alappuzha (Alleppey)", "Alleppey", "Kerala", 9.4866, 76.3193),
      rail("VAK", "Varkala Sivagiri", "Varkala", "Kerala", 8.7351, 76.7219),
      rail("CLT", "Kozhikode (Calicut)", "Kozhikode / Wayanad", "Kerala", 11.2470, 75.7810),

      // --- Major Indian Bus Stations / ISBTs / Bus Stands ---
      bus("kashmere_gate", "Kashmere Gate ISBT", "Delhi", "Delhi", 28.6675, 77.2282, "ISBT", listOf("isbt delhi", "maharana pratap")),
      bus("anand_vihar_isbt", "Anand Vihar ISBT", "Delhi", "Delhi", 28.6470, 77.3150, "ISBT", listOf("vivekanand")),
      bus("sarai_kale_khan", "Sarai Kale Khan ISBT", "Delhi", "Delhi", 28.5890, 77.2568, "ISBT"),
      bus("majnu_ka_tila", "Majnu Ka Tila Volvo Bus Hub", "Delhi", "Delhi", 28.7024, 77.2266, "VOLVO", listOf("himachal", "manali bus")),
      bus("baraut_bus_stand", "Baraut Roadways Bus Stand", "Baraut", "Uttar Pradesh", 29.0997, 77.2606, "UPSRTC"),
      bus("baghpat_bus_stand", "Baghpat Bus Stand", "Baghpat", "Uttar Pradesh", 28.9430, 77.2186, "UPSRTC"),
      bus("kaushambi_bus", "Kaushambi ISBT Bus Terminal", "Ghaziabad", "Uttar Pradesh", 28.6455, 77.3243, "UPSRTC"),
      bus("noida_sec37_bus", "Noida Sector 37 / Botanical Bus Hub", "Noida", "Uttar Pradesh", 28.5639, 77.3340, "BUS"),
      bus("gurugram_bus_stand", "Gurugram IFFCO Chowk / Bus Stand", "Gurugram", "Haryana", 28.4774, 77.0725, "HRTC"),
      bus("meerut_sohrab_gate", "Meerut Bhainsali & Sohrab Gate Bus Stand", "Meerut", "Uttar Pradesh", 28.9830, 77.7050, "UPSRTC"),
      bus("muzaffarnagar_bus", "Muzaffarnagar Roadways Bus Stand", "Muzaffarnagar", "Uttar Pradesh", 29.4727, 77.7085, "UPSRTC"),
      bus("saharanpur_bus", "Saharanpur Bus Stand", "Saharanpur", "Uttar Pradesh", 29.9640, 77.5495, "UPSRTC"),
      bus("haridwar_bus_stand", "Haridwar Roadways & GMOU Bus Stand", "Haridwar", "Uttarakhand", 29.9465, 78.1560, "UTC"),
      bus("rishikesh_bus_stand", "Rishikesh ISBT & Bus Stand", "Rishikesh", "Uttarakhand", 30.1045, 78.2896, "UTC"),
      bus("dehradun_isbt", "Dehradun ISBT Bus Terminal", "Dehradun", "Uttarakhand", 30.2898, 77.9977, "ISBT"),
      bus("mussoorie_bus", "Mussoorie Library / Picture Palace Bus Stand", "Mussoorie", "Uttarakhand", 30.4590, 78.0680, "UTC"),
      bus("haldwani_bus_stand", "Haldwani Roadways Bus Stand", "Haldwani", "Uttarakhand", 29.2185, 79.5142, "UTC"),
      bus("nainital_tallital", "Nainital Tallital Bus Stand", "Nainital", "Uttarakhand", 29.3802, 79.4618, "UTC"),
      bus("chandigarh_sec43", "Chandigarh Sector 43 ISBT", "Chandigarh", "Chandigarh", 30.7145, 76.7435, "ISBT"),
      bus("chandigarh_sec17", "Chandigarh Sector 17 Bus Stand", "Chandigarh", "Chandigarh", 30.7405, 76.7834, "CTU"),
      bus("shimla_tutikandi", "Shimla Tutikandi ISBT", "Shimla", "Himachal Pradesh", 31.0928, 77.1453, "ISBT"),
      bus("manali_bus_stand", "Manali HRTC & Private Bus Stand", "Manali", "Himachal Pradesh", 32.2432, 77.1892, "HRTC"),
      bus("bhuntar_kasol_bus", "Bhuntar / Kasol Bus Stand", "Kasol", "Himachal Pradesh", 31.8842, 77.1476, "HRTC"),
      bus("dharamshala_bus", "Dharamshala / McLeod Ganj Bus Stand", "Dharamshala", "Himachal Pradesh", 32.2165, 76.3195, "HRTC"),
      bus("jammu_bus_stand", "Jammu General Bus Stand", "Jammu", "Jammu & Kashmir", 32.7311, 74.8594, "JKSRTC"),
      bus("srinagar_trc", "Srinagar TRC / Batamaloo Bus Stand", "Srinagar", "Jammu & Kashmir", 34.0736, 74.8124, "JKSRTC"),
      bus("leh_bus_stand", "Leh JKSRTC & Ladakh Bus Stand", "Leh", "Ladakh", 34.1489, 77.5754, "BUS"),
      bus("jaipur_sindhi_camp", "Jaipur Sindhi Camp Central Bus Stand", "Jaipur", "Rajasthan", 26.9225, 75.7985, "RSRTC"),
      bus("udaipur_udiapol", "Udaipur Udiapol Central Bus Stand", "Udaipur", "Rajasthan", 24.5736, 73.6948, "RSRTC"),
      bus("jodhpur_paota", "Jodhpur Paota / Rai Ka Bagh Bus Stand", "Jodhpur", "Rajasthan", 26.2923, 73.0385, "RSRTC"),
      bus("jaisalmer_bus", "Jaisalmer Roadways Bus Stand", "Jaisalmer", "Rajasthan", 26.9125, 70.9165, "RSRTC"),
      bus("agra_isbt", "Agra ISBT Bus Terminal", "Agra", "Uttar Pradesh", 27.2116, 77.9685, "ISBT"),
      bus("mathura_bus_stand", "Mathura New Bus Stand", "Mathura", "Uttar Pradesh", 27.4930, 77.6745, "UPSRTC"),
      bus("ayodhya_bus_stand", "Ayodhya Dham Bus Stand", "Ayodhya", "Uttar Pradesh", 26.7875, 82.1985, "UPSRTC"),
      bus("lucknow_alambagh", "Lucknow Alambagh ISBT", "Lucknow", "Uttar Pradesh", 26.8141, 80.9035, "ISBT"),
      bus("kanpur_jhakarkati", "Kanpur Jhakarkati Bus Stand", "Kanpur", "Uttar Pradesh", 26.4470, 80.3480, "UPSRTC"),
      bus("varanasi_cantt_bus", "Varanasi Cantt Chaudhry Charan Singh Bus Stand", "Varanasi", "Uttar Pradesh", 25.3248, 82.9873, "UPSRTC"),
      bus("prayagraj_civil_lines", "Prayagraj Civil Lines Bus Stand", "Prayagraj", "Uttar Pradesh", 25.4526, 81.8355, "UPSRTC"),
      bus("gorakhpur_bus_stand", "Gorakhpur Roadways Bus Stand", "Gorakhpur", "Uttar Pradesh", 26.7565, 83.3765, "UPSRTC"),
      bus("patna_bairiya", "Patna Pataliputra (Bairiya) ISBT", "Patna", "Bihar", 25.5655, 85.1889, "ISBT"),
      bus("siliguri_bus", "Siliguri Tenzing Norgay Bus Terminus", "Siliguri", "West Bengal", 26.7261, 88.4265, "NBSTC"),
      bus("gangtok_snt", "Gangtok SNT Central Bus Terminus", "Gangtok", "Sikkim", 27.3266, 88.6134, "SNT"),
      bus("guwahati_isbt", "Guwahati ISBT (Betkuchi)", "Guwahati", "Assam", 26.1180, 91.7440, "ISBT"),
      bus("shillong_polo", "Shillong Polo / Khyndailad Bus Stand", "Shillong", "Meghalaya", 25.5790, 91.8942, "MTC"),
      bus("kolkata_esplanade", "Kolkata Esplanade Bus Terminus", "Kolkata", "West Bengal", 22.5646, 88.3524, "WBTC"),
      bus("bhubaneswar_isbt", "Bhubaneswar Baramunda ISBT", "Bhubaneswar", "Odisha", 20.2788, 85.7988, "ISBT"),
      bus("ahmedabad_geeta_mandir", "Ahmedabad Geeta Mandir GSRTC Hub", "Ahmedabad", "Gujarat", 23.0132, 72.5934, "GSRTC"),
      bus("surat_bus_stand", "Surat Central GSRTC Bus Terminal", "Surat", "Gujarat", 21.2030, 72.8390, "GSRTC"),
      bus("vadodara_bus", "Vadodara Central Bus Stand", "Vadodara", "Gujarat", 22.3095, 73.1825, "GSRTC"),
      bus("mumbai_central_msrtc", "Mumbai Central & Dadar MSRTC Bus Terminal", "Mumbai", "Maharashtra", 18.9701, 72.8202, "MSRTC"),
      bus("mumbai_borivali_bus", "Borivali Nancy Colony MSRTC Bus Stand", "Mumbai", "Maharashtra", 19.2288, 72.8625, "MSRTC"),
      bus("pune_swargate", "Pune Swargate Bus Stand", "Pune", "Maharashtra", 18.5018, 73.8636, "MSRTC"),
      bus("pune_shivajinagar", "Pune Wakdewadi / Shivajinagar Bus Stand", "Pune", "Maharashtra", 18.5325, 73.8512, "MSRTC"),
      bus("nashik_cbs", "Nashik Central Bus Stand (CBS)", "Nashik", "Maharashtra", 20.0020, 73.7845, "MSRTC"),
      bus("nagpur_ganeshpeth", "Nagpur Ganeshpeth MSRTC Bus Stand", "Nagpur", "Maharashtra", 21.1422, 79.0910, "MSRTC"),
      bus("panaji_kadamba", "Panaji Kadamba (KTC) Bus Stand", "Panaji / North Goa", "Goa", 15.4932, 73.8396, "KTC"),
      bus("mapusa_bus", "Mapusa KTC Bus Stand", "North Goa", "Goa", 15.5915, 73.8095, "KTC"),
      bus("margao_ktc", "Margao KTC Inter-State Bus Stand", "South Goa", "Goa", 15.2912, 73.9636, "KTC"),
      bus("bengaluru_majestic", "Bengaluru Kempegowda (Majestic) Bus Station", "Bengaluru", "Karnataka", 12.9767, 77.5713, "KSRTC"),
      bus("bengaluru_shantinagar", "Bengaluru Shantinagar KSRTC Terminus", "Bengaluru", "Karnataka", 12.9562, 77.5936, "KSRTC"),
      bus("mysuru_bus", "Mysuru Suburban KSRTC Bus Stand", "Mysuru", "Karnataka", 12.3136, 76.6581, "KSRTC"),
      bus("hyderabad_mgbs", "Hyderabad MGBS (Imlibun) Bus Station", "Hyderabad", "Telangana", 17.3782, 78.4812, "TSRTC"),
      bus("hyderabad_jbs", "Secunderabad Jubilee Bus Station (JBS)", "Hyderabad", "Telangana", 17.4484, 78.4979, "TSRTC"),
      bus("vijayawada_pnbs", "Vijayawada Pandit Nehru Bus Station (PNBS)", "Vijayawada", "Andhra Pradesh", 16.5103, 80.6186, "APSRTC"),
      bus("vizag_dwaraka", "Visakhapatnam Dwaraka Bus Complex", "Visakhapatnam", "Andhra Pradesh", 17.7267, 83.3046, "APSRTC"),
      bus("chennai_cmbt", "Chennai CMBT (Koyambedu) Bus Terminus", "Chennai", "Tamil Nadu", 13.0695, 80.2055, "CMBT"),
      bus("chennai_kcbt", "Chennai Kilambakkam (KCBT) Bus Terminus", "Chennai", "Tamil Nadu", 12.8719, 80.0706, "KCBT"),
      bus("coimbatore_gandhipuram", "Coimbatore Gandhipuram Central Bus Stand", "Coimbatore", "Tamil Nadu", 11.0183, 76.9685, "TNSTC"),
      bus("ooty_atc", "Ooty ATC Central Bus Stand", "Ooty", "Tamil Nadu", 11.4046, 76.6961, "TNSTC"),
      bus("madurai_mgr", "Madurai MGR (Mattuthavani) Bus Stand", "Madurai", "Tamil Nadu", 9.9467, 78.1570, "TNSTC"),
      bus("kochi_vyttila", "Kochi Vyttila Mobility Hub Bus Terminal", "Kochi", "Kerala", 9.9675, 76.3204, "KSRTC"),
      bus("munnar_ksrtc", "Munnar KSRTC Bus Stand", "Munnar", "Kerala", 10.0750, 77.0586, "KSRTC"),
      bus("trivandrum_thampanoor", "Thiruvananthapuram Thampanoor Bus Stand", "Thiruvananthapuram", "Kerala", 8.4882, 76.9511, "KSRTC"),
    )

  private val stationIntentKeywords =
    setOf(
      "station",
      "stations",
      "stn",
      "railway",
      "railways",
      "rail",
      "train",
      "trains",
      "jn",
      "junction",
      "terminus",
      "terminal",
      "bus",
      "stand",
      "isbt",
      "depot",
      "hub",
      "stop",
    )

  fun isStationSearchQuery(query: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("[\\s,()/\\-]+")).filter { it.isNotBlank() }
    if (tokens.any { it in stationIntentKeywords }) return true
    val upper = query.trim().uppercase()
    return upper.length in 3..5 && ALL_STATIONS.any { it.code.equals(upper, ignoreCase = true) }
  }

  fun searchStations(
    query: String,
    typeFilter: StationType? = null,
    limit: Int = 30,
  ): List<TransitStation> {
    val clean = query.trim().lowercase()
    val pool =
      if (typeFilter != null) ALL_STATIONS.filter { it.type == typeFilter } else ALL_STATIONS
    if (clean.isBlank()) return pool.take(limit)

    val rawTokens = clean.split(Regex("[\\s,()/\\-]+")).filter { it.isNotBlank() }
    val asksRailwayOnly =
      typeFilter == null &&
        rawTokens.any { it in setOf("railway", "railways", "rail", "train", "trains", "jn", "junction") } &&
        !rawTokens.contains("bus") &&
        !rawTokens.contains("isbt")
    val asksBusOnly =
      typeFilter == null &&
        rawTokens.any { it in setOf("bus", "isbt", "stand", "depot", "ksrtc", "msrtc", "upsrtc", "hrtc", "rsrtc") } &&
        !rawTokens.any { it in setOf("railway", "railways", "rail", "train", "trains") }

    val typedPool =
      when {
        typeFilter != null -> pool
        asksRailwayOnly -> pool.filter { it.type == StationType.RAILWAY }
        asksBusOnly -> pool.filter { it.type == StationType.BUS }
        else -> pool
      }

    val coreTokens = rawTokens.filter { it !in stationIntentKeywords }
    if (coreTokens.isEmpty()) {
      // User searched generic "station", "railway station", "bus station", "isbt", etc. -> return all stations!
      return typedPool.take(limit)
    }

    val scored =
      typedPool.mapNotNull { st ->
        val nameLower = st.name.lowercase()
        val cityLower = st.city.lowercase()
        val stateLower = st.state.lowercase()
        val codeLower = st.code.lowercase()
        val aliasBlob = st.aliases.joinToString(" ").lowercase()
        val fullBlob = "$nameLower $codeLower $cityLower $stateLower $aliasBlob"

        val allMatch = coreTokens.all { tok -> fullBlob.contains(tok) }
        if (!allMatch) return@mapNotNull null

        val joinedCore = coreTokens.joinToString(" ")
        val score =
          when {
            codeLower == joinedCore -> 100
            cityLower == joinedCore -> 90
            nameLower.startsWith(joinedCore) -> 80
            cityLower.startsWith(joinedCore) -> 70
            nameLower.contains(joinedCore) -> 60
            aliasBlob.contains(joinedCore) -> 50
            else -> 30
          }
        st to score
      }

    return scored
      .sortedWith(compareByDescending<Pair<TransitStation, Int>> { it.second }.thenBy { it.first.name })
      .map { it.first }
      .take(limit)
  }

  fun findStationByQuery(query: String): TransitStation? {
    val raw = query.trim()
    if (raw.isBlank()) return null
    val lower = raw.lowercase()
    val codeInParens = Regex("\\(([A-Za-z]{2,6})\\)").find(raw)?.groupValues?.getOrNull(1)
    if (!codeInParens.isNullOrBlank()) {
      ALL_STATIONS.firstOrNull { it.code.equals(codeInParens, ignoreCase = true) }?.let { return it }
    }
    ALL_STATIONS.firstOrNull {
      it.name.equals(raw, ignoreCase = true) ||
        it.searchDisplayLabel.equals(raw, ignoreCase = true) ||
        (raw.length in 3..5 && it.code.equals(raw, ignoreCase = true))
    }?.let { return it }

    val cleanCity = raw.substringBefore(",").substringBefore("(").trim().lowercase()
    val strippedCity =
      cleanCity
        .removeSuffix("railway station")
        .removeSuffix("bus station")
        .removeSuffix("bus stand")
        .removeSuffix("station")
        .removeSuffix("junction")
        .removeSuffix("terminal")
        .removeSuffix("isbt")
        .trim()
    return ALL_STATIONS.firstOrNull {
      it.name.lowercase() == cleanCity ||
        it.aliases.any { a -> a.equals(cleanCity, ignoreCase = true) } ||
        (
          (lower.contains("station") || lower.contains("isbt") || lower.contains("stand") || lower.contains("jn")) &&
            strippedCity.length >= 3 &&
            (it.city.lowercase() == strippedCity || it.name.lowercase().contains(strippedCity))
        )
    }
  }

  fun findStationCoords(query: String): GeoPoint? {
    val match = findStationByQuery(query) ?: return null
    return GeoPoint(match.lat, match.lon, match.searchDisplayLabel)
  }
}
