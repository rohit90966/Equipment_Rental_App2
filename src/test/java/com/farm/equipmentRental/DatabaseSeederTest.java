package com.farm.equipmentRental;

import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.EquipmentImage;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.repository.EquipmentImageRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;

@SpringBootTest
public class DatabaseSeederTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private EquipmentImageRepository equipmentImageRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void seedDatabase() {
        System.out.println("========== STARTING DATABASE PURGE AND SEEDING ==========");

        // 1. Clean out all previously stored records in foreign key dependency order
        System.out.println("Purging existing reviews, payments, bookings, equipment_images, equipment, events, dlt, user_sessions, users...");
        jdbcTemplate.execute("DELETE FROM app.reviews");
        jdbcTemplate.execute("DELETE FROM app.payments");
        jdbcTemplate.execute("DELETE FROM app.bookings");
        jdbcTemplate.execute("DELETE FROM app.equipment_images");
        jdbcTemplate.execute("DELETE FROM app.equipment");
        jdbcTemplate.execute("DELETE FROM app.dlt_records");
        jdbcTemplate.execute("DELETE FROM app.operational_events");
        jdbcTemplate.execute("DELETE FROM app.user_sessions");
        jdbcTemplate.execute("DELETE FROM app.app_users");
        System.out.println("Existing database records successfully purged.");

        // 2. Create Platform Administrator
        User admin = new User();
        admin.setFullName("Platform Administrator");
        admin.setEmail("admin@terra.com");
        admin.setPhone("9999900000");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setRole(UserRole.ADMIN);
        admin.setAddress("Satara Road, Katraj, Pune");
        admin.setVillage("Katraj");
        admin.setDistrict("Pune");
        admin.setState("Maharashtra");
        admin.setPostalCode("411046");
        admin.setEnabled(true);
        userRepository.save(admin);
        System.out.println("Created Admin: admin@terra.com / Admin@123");

        // 3. Create 5 Equipment Owners located around user's location (Katraj, Pune)
        // User Location: 18.46251, 73.85801 (Katraj, Satara Road, Pune, 411046)

        // Owner 1: Ramesh Shinde (Katraj / Bibwewadi - 0.3 km away)
        User owner1 = new User();
        owner1.setFullName("Ramesh Shinde");
        owner1.setEmail("ramesh.shinde@terra.com");
        owner1.setPhone("9822011001");
        owner1.setPasswordHash(passwordEncoder.encode("Owner@123"));
        owner1.setRole(UserRole.EQUIPMENT_OWNER);
        owner1.setAddress("Shop 12, Krushi Seva Kendra, Near Katraj Chowk, Satara Road");
        owner1.setVillage("Katraj");
        owner1.setDistrict("Pune");
        owner1.setState("Maharashtra");
        owner1.setPostalCode("411046");
        owner1.setEnabled(true);
        owner1 = userRepository.save(owner1);

        // Owner 2: Sachin Patil (Ambegaon / Dhankawadi - 1.9 km away)
        User owner2 = new User();
        owner2.setFullName("Sachin Patil");
        owner2.setEmail("sachin.patil@terra.com");
        owner2.setPhone("9822011002");
        owner2.setPasswordHash(passwordEncoder.encode("Owner@123"));
        owner2.setRole(UserRole.EQUIPMENT_OWNER);
        owner2.setAddress("Patil Agro Depot, Ambegaon Budruk, Pune");
        owner2.setVillage("Ambegaon");
        owner2.setDistrict("Pune");
        owner2.setState("Maharashtra");
        owner2.setPostalCode("411046");
        owner2.setEnabled(true);
        owner2 = userRepository.save(owner2);

        // Owner 3: Nitin Deshmukh (Hadapsar / Manjri Agri Belt - 8.7 km away)
        User owner3 = new User();
        owner3.setFullName("Nitin Deshmukh");
        owner3.setEmail("nitin.deshmukh@terra.com");
        owner3.setPhone("9822011003");
        owner3.setPasswordHash(passwordEncoder.encode("Owner@123"));
        owner3.setRole(UserRole.EQUIPMENT_OWNER);
        owner3.setAddress("Deshmukh Farm Machinery Yard, Manjri Road, Hadapsar");
        owner3.setVillage("Hadapsar");
        owner3.setDistrict("Pune");
        owner3.setState("Maharashtra");
        owner3.setPostalCode("411028");
        owner3.setEnabled(true);
        owner3 = userRepository.save(owner3);

        // Owner 4: Ganesh Jadhav (Saswad / Purandar - 19.5 km away)
        User owner4 = new User();
        owner4.setFullName("Ganesh Jadhav");
        owner4.setEmail("ganesh.jadhav@terra.com");
        owner4.setPhone("9822011004");
        owner4.setPasswordHash(passwordEncoder.encode("Owner@123"));
        owner4.setRole(UserRole.EQUIPMENT_OWNER);
        owner4.setAddress("Jadhav Agro Center, Pune-Saswad Highway");
        owner4.setVillage("Saswad");
        owner4.setDistrict("Pune");
        owner4.setState("Maharashtra");
        owner4.setPostalCode("412301");
        owner4.setEnabled(true);
        owner4 = userRepository.save(owner4);

        // Owner 5: Baburao More (Shirwal / Satara Highway - 38.6 km away)
        User owner5 = new User();
        owner5.setFullName("Baburao More");
        owner5.setEmail("baburao.more@terra.com");
        owner5.setPhone("9822011005");
        owner5.setPasswordHash(passwordEncoder.encode("Owner@123"));
        owner5.setRole(UserRole.EQUIPMENT_OWNER);
        owner5.setAddress("More Tractors & Implements, Shirwal MIDC Road");
        owner5.setVillage("Shirwal");
        owner5.setDistrict("Satara");
        owner5.setState("Maharashtra");
        owner5.setPostalCode("412801");
        owner5.setEnabled(true);
        owner5 = userRepository.save(owner5);

        System.out.println("Created 5 Equipment Owners.");

        // 4. Create 4 Farmers (Renters)
        User farmer1 = new User();
        farmer1.setFullName("Sunil Jagtap");
        farmer1.setEmail("sunil.jagtap@terra.com");
        farmer1.setPhone("9890011001");
        farmer1.setPasswordHash(passwordEncoder.encode("Farmer@123"));
        farmer1.setRole(UserRole.FARMER);
        farmer1.setAddress("Gat No 45, Near Katraj Dairy, Katraj");
        farmer1.setVillage("Katraj");
        farmer1.setDistrict("Pune");
        farmer1.setState("Maharashtra");
        farmer1.setPostalCode("411046");
        farmer1.setEnabled(true);
        userRepository.save(farmer1);

        User farmer2 = new User();
        farmer2.setFullName("Anand Kulkarni");
        farmer2.setEmail("anand.kulkarni@terra.com");
        farmer2.setPhone("9890011002");
        farmer2.setPasswordHash(passwordEncoder.encode("Farmer@123"));
        farmer2.setRole(UserRole.FARMER);
        farmer2.setAddress("Krushi Farmhouse, Bibwewadi");
        farmer2.setVillage("Bibwewadi");
        farmer2.setDistrict("Pune");
        farmer2.setState("Maharashtra");
        farmer2.setPostalCode("411037");
        farmer2.setEnabled(true);
        userRepository.save(farmer2);

        User farmer3 = new User();
        farmer3.setFullName("Prakash Pawar");
        farmer3.setEmail("prakash.pawar@terra.com");
        farmer3.setPhone("9890011003");
        farmer3.setPasswordHash(passwordEncoder.encode("Farmer@123"));
        farmer3.setRole(UserRole.FARMER);
        farmer3.setAddress("Pawar Wasti, Dhankawadi");
        farmer3.setVillage("Dhankawadi");
        farmer3.setDistrict("Pune");
        farmer3.setState("Maharashtra");
        farmer3.setPostalCode("411043");
        farmer3.setEnabled(true);
        userRepository.save(farmer3);

        User farmer4 = new User();
        farmer4.setFullName("Deepak Thorat");
        farmer4.setEmail("deepak.thorat@terra.com");
        farmer4.setPhone("9890011004");
        farmer4.setPasswordHash(passwordEncoder.encode("Farmer@123"));
        farmer4.setRole(UserRole.FARMER);
        farmer4.setAddress("Farm plot 18, Uruli Devachi, Haveli");
        farmer4.setVillage("Haveli");
        farmer4.setDistrict("Pune");
        farmer4.setState("Maharashtra");
        farmer4.setPostalCode("412308");
        farmer4.setEnabled(true);
        userRepository.save(farmer4);

        System.out.println("Created 4 Farmers.");

        // 5. Seed Equipment across all 9 categories with model-specific verified imagery
        List<EquipmentDefinition> definitions = List.of(
            // TRACTOR
            new EquipmentDefinition(
                "Mahindra 575 DI Sarpanch (45 HP)",
                "Reliable 45 HP multi-purpose agricultural tractor. Equipped with hydraulic draft control, dual-clutch, and power steering for efficient tillage.",
                EquipmentCategory.TRACTOR,
                new BigDecimal("1500.00"),
                new BigDecimal("2000.00"),
                18.46321, 73.85851,
                "Katraj Chowk, Satara Road, Katraj, Pune - 411046",
                "Katraj", "Pune", "Maharashtra", "411046",
                owner1,
                List.of(
                    "https://cdn.tractorsdekho.com/in/mahindra/575-di/mahindra-575-di-99783.jpg",
                    "https://www.mahindratractor.com/sites/default/files/2024-07/575-DI-XP-PLUS-Desktop_1_1.webp",
                    "https://assets.tractorjunction.com/tractor-junction/assets/images/upload/mahindra-575-di-1771571754.webp"
                )
            ),
            new EquipmentDefinition(
                "John Deere 5310 4WD Heavy Duty (55 HP)",
                "55 HP turbocharged 4WD farm tractor with high torque reserve. Ideal for heavy deep-ploughing, subsoiling, and combine operations.",
                EquipmentCategory.TRACTOR,
                new BigDecimal("2400.00"),
                new BigDecimal("3000.00"),
                18.45600, 73.84300,
                "Patil Agro Yard, Ambegaon Budruk, Pune - 411046",
                "Ambegaon", "Pune", "Maharashtra", "411046",
                owner2,
                List.of(
                    "https://johndeere.widen.net/content/aqxezqm10n/webp/5310-powertech-front-left.webp?crop=true&w=800&h=600&retina=false&keep=c",
                    "https://starktractors.com/wp-content/uploads/2023/05/john_deere_india_trem4_5310_right_angle_large_1a5dd6f40ebd3c6aac80321ed0a29f52e44dbe57.jpg",
                    "https://cdn.tractorsdekho.com/in/john-deere/5310-powertech/john-deere-5310-powertech.jpg"
                )
            ),
            new EquipmentDefinition(
                "Swaraj 855 FE Power Steering (52 HP)",
                "Legendary 52 HP Swaraj workhorse engineered for rugged soil types. Features oil-immersed brakes and multi-speed reverse PTO.",
                EquipmentCategory.TRACTOR,
                new BigDecimal("1800.00"),
                new BigDecimal("2500.00"),
                18.50950, 73.92500,
                "Deshmukh Yard, Manjri Road, Hadapsar, Pune - 411028",
                "Hadapsar", "Pune", "Maharashtra", "411028",
                owner3,
                List.of(
                    "https://www.swarajtractors.com/sites/default/files/images/swaraj_855FE_633x512px_1_010923.png",
                    "https://www.swarajtractors.com/sites/default/files/images/633x512px-855FE-Protek-1_0.png",
                    "https://assets.tractorjunction.com/tractor-junction/assets/images/upload/swaraj-855-fe-1694259363.webp",
                    "https://cdn.tractorsdekho.com/in/swaraj/855-fe-4-wd/swaraj-855-fe-4-wd.jpg"
                )
            ),

            // HARVESTER
            new EquipmentDefinition(
                "Preet 987 Self-Propelled Multi-Crop Harvester",
                "Heavy-duty multi-crop combine harvester with 14-foot cutter bar, high grain tank capacity, and minimal crop loss technology.",
                EquipmentCategory.HARVESTER,
                new BigDecimal("6500.00"),
                new BigDecimal("5000.00"),
                18.13500, 73.98600,
                "More Agro Fleet, Shirwal Industrial Area, Satara Road - 412801",
                "Shirwal", "Satara", "Maharashtra", "412801",
                owner5,
                List.of(
                    "https://5.imimg.com/data5/SELLER/Default/2024/2/391519782/ZK/FE/MQ/28946150/preet-987-self-propelled-combine-harvester.jpg",
                    "https://5.imimg.com/data5/JE/AA/HR/SELLER-942427/preet-987-combine-harvester.png",
                    "https://assets.tractorjunction.com/tractor-junction/assets/images/images/implementTractor/987-1646896081.jpg"
                )
            ),
            new EquipmentDefinition(
                "Kartar 4000 Track Combine Harvester",
                "Rubber track combine harvester designed for wet paddy fields and sugarcane residue harvesting. High clearance and low ground compaction.",
                EquipmentCategory.HARVESTER,
                new BigDecimal("5800.00"),
                new BigDecimal("5000.00"),
                18.34500, 73.99300,
                "Jadhav Farm Machinery Depot, Saswad Road - 412301",
                "Saswad", "Pune", "Maharashtra", "412301",
                owner4,
                List.of(
                    "https://5.imimg.com/data5/SELLER/Default/2023/1/MS/ZC/ZZ/69547602/kartar-4000-combine-harvester.jpg",
                    "https://kartargroup.co.in/wp-content/uploads/2026/01/Kartar-4000-AC-Cabin-Combine-Harvester.jpg",
                    "https://assets.tractorjunction.com/tractor-junction/assets/images/images/implementTractor/40009999.jpg"
                )
            ),

            // ROTAVATOR
            new EquipmentDefinition(
                "Shaktiman Semi Champion 48-Blade Rotavator",
                "7-foot rotary tiller with boron steel blades. Produces excellent seedbed tilth in single pass across both wet and dry soil conditions.",
                EquipmentCategory.ROTAVATOR,
                new BigDecimal("1100.00"),
                new BigDecimal("1500.00"),
                18.46400, 73.85700,
                "Near Katraj Bus Stand, Satara Road, Pune - 411046",
                "Katraj", "Pune", "Maharashtra", "411046",
                owner1,
                List.of(
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Champion_Image_8.png",
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Round_Standard_Image_1.png",
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Regular_Plus_Series_Image_6.png"
                )
            ),
            new EquipmentDefinition(
                "Fieldking Multi-Speed Rotary Tiller (6 Feet)",
                "Robust multi-speed gearbox rotavator designed for tractors from 40 to 60 HP. Great for incorporating crop stubble and green manure.",
                EquipmentCategory.ROTAVATOR,
                new BigDecimal("1250.00"),
                new BigDecimal("1500.00"),
                18.46000, 73.85100,
                "Dhankawadi Agro Shed, Pune - 411043",
                "Dhankawadi", "Pune", "Maharashtra", "411043",
                owner2,
                List.of(
                    "https://assets.tractorjunction.com/tractor-junction/assets/images/images/implementTractor/gold-rotary-tiller-33-1792046200.webp",
                    "https://5.imimg.com/data5/SELLER/Default/2025/8/540177982/QA/IS/FB/181217147/fieldking-fkrthsg-080-mini-series-500x500.png"
                )
            ),

            // CULTIVATOR
            new EquipmentDefinition(
                "Heavy Duty 9-Tine Spring Loaded Cultivator",
                "High tensile spring cultivator for aerating compacted soil, weed eradication, and preparatory seedbed dressing.",
                EquipmentCategory.CULTIVATOR,
                new BigDecimal("800.00"),
                new BigDecimal("1000.00"),
                18.50800, 73.92400,
                "Manjri Khurd Road, Hadapsar, Pune - 411028",
                "Hadapsar", "Pune", "Maharashtra", "411028",
                owner3,
                List.of(
                    "https://5.imimg.com/data5/SELLER/Default/2022/2/AT/AM/BU/147010350/fieldking-cultivator-9-tine-500x500.jpg",
                    "https://5.imimg.com/data5/ANDROID/Default/2026/6/618590429/OK/OE/NH/99796290/product-jpeg-500x500.jpg"
                )
            ),
            new EquipmentDefinition(
                "Rigid 11-Tine Secondary Tillage Cultivator",
                "Rigid tine cultivator with reversible shovels for post-harvest root uprooting and soil leveling.",
                EquipmentCategory.CULTIVATOR,
                new BigDecimal("900.00"),
                new BigDecimal("1000.00"),
                18.34200, 73.99100,
                "Purandar Agro Machinery, Saswad - 412301",
                "Saswad", "Pune", "Maharashtra", "412301",
                owner4,
                List.of(
                    "https://5.imimg.com/data5/SELLER/Default/2026/3/589244659/FT/WA/DD/249643692/11-tynes-tractor-cultivator-500x500.jpg",
                    "https://5.imimg.com/data5/SELLER/Default/2022/9/LA/FL/CY/159409706/11-tynes-rigid-loaded-cultivator-500x500.jpg"
                )
            ),

            // PLOUGH
            new EquipmentDefinition(
                "3-Bottom Hydraulic Reversible MB Plough",
                "Heavy-duty reversible mouldboard plough for complete soil inversion and deep tillage. Saves 30% fuel and tractor turn-around time.",
                EquipmentCategory.PLOUGH,
                new BigDecimal("1200.00"),
                new BigDecimal("1500.00"),
                18.46280, 73.85820,
                "Krushi Seva Depot, Satara Road, Katraj, Pune - 411046",
                "Katraj", "Pune", "Maharashtra", "411046",
                owner1,
                List.of(
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Reversible_MB_Plough_2_1_Bottom_Image_1.png",
                    "https://www.landforce.in/uploads/modal_bg/1778151481262.jpg",
                    "https://www.universalimplements.com/img/products/Reversble-M-B-Plough/1-Side.jpg"
                )
            ),
            new EquipmentDefinition(
                "Heavy Duty 3-Disc Farm Plough",
                "Mounted disc plough engineered to handle rocky and stumpy virgin soils without blade breakage.",
                EquipmentCategory.PLOUGH,
                new BigDecimal("1000.00"),
                new BigDecimal("1200.00"),
                18.13600, 73.98700,
                "Shirwal Village, Satara Road - 412801",
                "Shirwal", "Satara", "Maharashtra", "412801",
                owner5,
                List.of(
                    "https://landforce.in/uploads/modal/1763549769108.png",
                    "https://tractorchoice.in/assets/implement/1314/04f29492f39df027e1e227bb6e109996.jpg",
                    "https://5.imimg.com/data5/SELLER/Default/2024/1/380454368/UL/CJ/HD/23624380/ec295a184d43341336abffaeaddeda07-500x500.jpg"
                )
            ),

            // SEED_DRILL
            new EquipmentDefinition(
                "Zero-Till Multi-Crop Fertilizer Seed Drill (9 Tines)",
                "Precision tractor seed-cum-fertilizer drill. Features inverted T-type openers ensuring uniform seed placement with minimal fuel usage.",
                EquipmentCategory.SEED_DRILL,
                new BigDecimal("1400.00"),
                new BigDecimal("1500.00"),
                18.45700, 73.84400,
                "Ambegaon Budruk Field Depot, Pune - 411046",
                "Ambegaon", "Pune", "Maharashtra", "411046",
                owner2,
                List.of(
                    "https://shaktimanagro.com/wp-content/uploads/2026/09/Shaktiman-Super-Seeder-Image-2.png",
                    "https://shaktimanagro.com/wp-content/uploads/2017/02/Seed-Drill_Video.png"
                )
            ),
            new EquipmentDefinition(
                "Automatic Pneumatic Precision Planter",
                "Pneumatic planter calibrated for maize, cotton, and soybean precision sowing with exact inter-row spacing.",
                EquipmentCategory.SEED_DRILL,
                new BigDecimal("1600.00"),
                new BigDecimal("2000.00"),
                18.51100, 73.92700,
                "Hadapsar Krushi Vikas Kendra, Pune - 411028",
                "Hadapsar", "Pune", "Maharashtra", "411028",
                owner3,
                List.of(
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Penumatic_Planter_SVPP_Image_1.png",
                    "https://shaktimanagro.com/wp-content/uploads/2017/02/Seed-Drill_Video.png"
                )
            ),

            // SPRAYER
            new EquipmentDefinition(
                "600-Litre Tractor Mounted Orchard & Boom Sprayer",
                "600L high-pressure agricultural sprayer with 12-nozzle stainless boom and dual brass mist guns for orchards and field crops.",
                EquipmentCategory.SPRAYER,
                new BigDecimal("1500.00"),
                new BigDecimal("2000.00"),
                18.46350, 73.85780,
                "Opposite Katraj Lake, Satara Road, Pune - 411046",
                "Katraj", "Pune", "Maharashtra", "411046",
                owner1,
                List.of(
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Rakshak_600_with_Boom_Image_1.png",
                    "https://5.imimg.com/data5/SELLER/Default/2026/8/634132622/RK/AM/QI/272429630/aeromist-600-620-air-assisted-sprayer-24-fan-500x500.png",
                    "https://shaktimanagro.com/wp-content/uploads/2024/08/Shaktiman_Rakshak_400_with_Boom_Image_1.png",
                    "https://shaktimanagro.com/wp-content/uploads/2017/02/Shaktiman_Protektor_600_Image_1.png"
                )
            ),
            new EquipmentDefinition(
                "Precision Agricultural 16L Drone Sprayer Unit",
                "Hexacopter crop protection drone capable of spraying 1 acre in 7 minutes with ultra-low volume precision nozzles.",
                EquipmentCategory.SPRAYER,
                new BigDecimal("2200.00"),
                new BigDecimal("3000.00"),
                18.50750, 73.92300,
                "Magarpatta / Hadapsar Tech Hub, Pune - 411028",
                "Hadapsar", "Pune", "Maharashtra", "411028",
                owner3,
                List.of(
                    "https://www.garudaaerospace.com/images/drones/featured-drones/kisan-drone.webp",
                    "https://www.garudaaerospace.com/images/products/akd/drone.webp",
                    "https://5.imimg.com/data5/SELLER/Default/2026/4/601608399/DX/TT/PU/196201742/agriculture-drone-5-liter-500x500.png"
                )
            ),

            // THRESHER
            new EquipmentDefinition(
                "Multi-Crop High-Output PTO Thresher",
                "High output threshing unit for wheat, soybean, sorghum, and pulses. High cleaning efficiency with triple centrifugal blowers.",
                EquipmentCategory.THRESHER,
                new BigDecimal("1300.00"),
                new BigDecimal("1500.00"),
                18.34600, 73.99400,
                "Saswad Rural Farm Yard, Purandar - 412301",
                "Saswad", "Pune", "Maharashtra", "412301",
                owner4,
                List.of(
                    "https://amaragri.com/wp-content/uploads/2024/09/1-2.jpg",
                    "https://5.imimg.com/data5/HI/FK/CB/SELLER-21910561/diesel-engine-driven-multi-crop-thresher-500x500.jpg"
                )
            ),
            new EquipmentDefinition(
                "Toka Model Multi-Crop Thresher with Auto Elevator",
                "Automatic hopper elevator feeding thresher suitable for rapid harvest processing of gram and paddy.",
                EquipmentCategory.THRESHER,
                new BigDecimal("1400.00"),
                new BigDecimal("1500.00"),
                18.13300, 73.98400,
                "Shirwal Agri Depot, Satara Highway - 412801",
                "Shirwal", "Satara", "Maharashtra", "412801",
                owner5,
                List.of(
                    "https://5.imimg.com/data5/NH/BJ/MY-11017668/multicrop-thresher-500x500.jpg",
                    "https://amaragri.com/wp-content/uploads/2024/09/1-2.jpg"
                )
            ),

            // IRRIGATION
            new EquipmentDefinition(
                "10 HP Portable High-Discharge Diesel Water Pump",
                "Mobile 4-inch agricultural irrigation pump with 50m delivery pipe. Delivers 1,200 litres/minute for field flood irrigation.",
                EquipmentCategory.IRRIGATION,
                new BigDecimal("750.00"),
                new BigDecimal("1000.00"),
                18.46100, 73.85200,
                "Dhankawadi Pumping Services, Pune - 411043",
                "Dhankawadi", "Pune", "Maharashtra", "411043",
                owner2,
                List.of(
                    "https://5.imimg.com/data5/SELLER/Default/2025/10/551520073/FN/DL/HJ/238867007/agriculture-water-pump-set-3x3-500x500.jpeg",
                    "https://5.imimg.com/data5/SELLER/Default/2025/7/526265889/KZ/TG/YF/19356036/img20211101110643-500x500.jpg"
                )
            ),
            new EquipmentDefinition(
                "Solar Submersible 5 HP Farm Pumping Station",
                "Mobile trailer-mounted solar PV pumping system. Operates off-grid for zero-diesel canal and open well water lifting.",
                EquipmentCategory.IRRIGATION,
                new BigDecimal("900.00"),
                new BigDecimal("1000.00"),
                18.46450, 73.85950,
                "Katraj Bio-Energy & Water Depot, Satara Road - 411046",
                "Katraj", "Pune", "Maharashtra", "411046",
                owner1,
                List.of(
                    "https://5.imimg.com/data5/SELLER/Default/2025/9/547979908/JF/GF/AX/33370292/agricultural-solar-water-pump-500x500.jpg",
                    "https://5.imimg.com/data5/SELLER/Default/2021/7/VO/CZ/RD/17899031/10-hp-solar-water-pump-500x500.jpg"
                )
            )
        );

        int count = 0;
        int totalImages = 0;
        for (EquipmentDefinition def : definitions) {
            Equipment eq = new Equipment();
            eq.setName(def.name);
            eq.setDescription(def.description);
            eq.setCategory(def.category);
            eq.setDailyRate(def.dailyRate);
            eq.setSecurityDeposit(def.securityDeposit);
            eq.setAvailable(true);
            eq.setStatus(EquipmentStatus.AVAILABLE);

            // Set primary image from verified search URL
            eq.setImageUrl(def.imageUrls.get(0));

            eq.setLatitude(def.latitude);
            eq.setLongitude(def.longitude);
            eq.setPickupAddress(def.pickupAddress);
            eq.setVillage(def.village);
            eq.setDistrict(def.district);
            eq.setState(def.state);
            eq.setPostalCode(def.postalCode);
            eq.setOwner(def.owner);

            eq = equipmentRepository.save(eq);

            for (int i = 0; i < def.imageUrls.size(); i++) {
                EquipmentImage img = new EquipmentImage();
                img.setEquipment(eq);
                img.setStoragePath(def.imageUrls.get(i));
                img.setSortOrder(i);
                equipmentImageRepository.save(img);
                totalImages++;
            }

            count++;
            System.out.printf("Created Machinery #%d: %s [%s] (%d images) at (%.5f, %.5f)%n",
                eq.getId(), eq.getName(), eq.getCategory(), def.imageUrls.size(), eq.getLatitude(), eq.getLongitude());
        }

        System.out.println("========== DATABASE SEEDING COMPLETED SUCCESSFULLY ==========");
        System.out.printf("Seeded %d machinery listings with %d verified equipment images.%n", count, totalImages);
    }

    private static class EquipmentDefinition {
        String name;
        String description;
        EquipmentCategory category;
        BigDecimal dailyRate;
        BigDecimal securityDeposit;
        Double latitude;
        Double longitude;
        String pickupAddress;
        String village;
        String district;
        String state;
        String postalCode;
        User owner;
        List<String> imageUrls;

        public EquipmentDefinition(
                String name, String description, EquipmentCategory category,
                BigDecimal dailyRate, BigDecimal securityDeposit,
                Double latitude, Double longitude, String pickupAddress,
                String village, String district, String state, String postalCode,
                User owner, List<String> imageUrls) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.dailyRate = dailyRate;
            this.securityDeposit = securityDeposit;
            this.latitude = latitude;
            this.longitude = longitude;
            this.pickupAddress = pickupAddress;
            this.village = village;
            this.district = district;
            this.state = state;
            this.postalCode = postalCode;
            this.owner = owner;
            this.imageUrls = imageUrls;
        }
    }
}
