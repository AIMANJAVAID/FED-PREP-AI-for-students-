package com.example.data.curriculum

data class CurriculumTopic(
    val id: String,
    val title: String
)

data class CurriculumChapter(
    val id: String,
    val number: Int,
    val title: String,
    val topics: List<CurriculumTopic>
)

data class CurriculumSubject(
    val id: String,
    val name: String,
    val category: String, // "Compulsory" or "Elective"
    val chapters: List<CurriculumChapter>
)

enum class EducationLevel(val label: String) {
    MATRIC("Matric (SSC)"),
    INTERMEDIATE("Intermediate (HSSC)")
}

enum class AcademicStream(val label: String, val level: EducationLevel) {
    MATRIC_BIO("Science (Biology)", EducationLevel.MATRIC),
    MATRIC_CS("Science (Computer Science)", EducationLevel.MATRIC),
    INTER_PRE_MED("Pre-Medical", EducationLevel.INTERMEDIATE),
    INTER_PRE_ENG("Pre-Engineering", EducationLevel.INTERMEDIATE),
    INTER_ICS_PHY("ICS (Physics)", EducationLevel.INTERMEDIATE),
    INTER_ICS_STAT("ICS (Statistics)", EducationLevel.INTERMEDIATE)
}

object FbiseCurriculum {

    const val BOARD_ID = "FBISE"
    const val BOARD_NAME = "Federal Board (FBISE)"
    const val DEFAULT_ACADEMIC_SESSION = "2026-2027"

    const val OFFICIAL_SYLLABUS_URL = "https://www.fbise.edu.pk/syllabus.php"
    const val OFFICIAL_ALLPAPER_URL = "https://www.fbise.edu.pk/allpaper.php"
    const val OFFICIAL_CURRICULUM_MODEL_PAPER_URL = "https://www.fbise.edu.pk/curriculum_model_paper.php"
    const val OFFICIAL_HOME_URL = "https://www.fbise.edu.pk/"

    val academicSessions = listOf("2025-2026", "2026-2027", "2027-2028")
    val supportedLanguages = listOf("English", "Bilingual (English + Urdu Terms)")

    fun classesForLevel(level: EducationLevel): List<Int> = when (level) {
        EducationLevel.MATRIC -> listOf(9, 10)
        EducationLevel.INTERMEDIATE -> listOf(11, 12)
    }

    fun levelForClass(classLevel: Int): EducationLevel =
        if (classLevel <= 10) EducationLevel.MATRIC else EducationLevel.INTERMEDIATE

    fun streamsForClass(classLevel: Int): List<AcademicStream> {
        val level = levelForClass(classLevel)
        return AcademicStream.entries.filter { it.level == level }
    }

    fun subjectsFor(classLevel: Int, stream: AcademicStream): List<CurriculumSubject> {
        val allowedIds = when (classLevel) {
            9, 10 -> {
                val base = mutableListOf(
                    "eng_$classLevel",
                    "urdu_$classLevel",
                    "isl_$classLevel",
                    "pst_$classLevel",
                    "quran_$classLevel",
                    "math_$classLevel",
                    "phy_$classLevel",
                    "chem_$classLevel"
                )
                if (stream == AcademicStream.MATRIC_BIO) base.add("bio_$classLevel")
                else base.add("cs_$classLevel")
                base
            }
            11 -> {
                val base = mutableListOf(
                    "eng_11",
                    "urdu_11",
                    "isl_11",
                    "quran_11"
                )
                when (stream) {
                    AcademicStream.INTER_PRE_MED -> base.addAll(listOf("phy_11", "chem_11", "bio_11"))
                    AcademicStream.INTER_PRE_ENG -> base.addAll(listOf("phy_11", "chem_11", "math_11"))
                    AcademicStream.INTER_ICS_PHY -> base.addAll(listOf("cs_11", "math_11", "phy_11"))
                    AcademicStream.INTER_ICS_STAT -> base.addAll(listOf("cs_11", "math_11", "stat_11"))
                    else -> base.addAll(listOf("phy_11", "chem_11", "math_11"))
                }
                base
            }
            else -> { // Class 12
                val base = mutableListOf(
                    "eng_12",
                    "urdu_12",
                    "pst_12",
                    "quran_12"
                )
                when (stream) {
                    AcademicStream.INTER_PRE_MED -> base.addAll(listOf("phy_12", "chem_12", "bio_12"))
                    AcademicStream.INTER_PRE_ENG -> base.addAll(listOf("phy_12", "chem_12", "math_12"))
                    AcademicStream.INTER_ICS_PHY -> base.addAll(listOf("cs_12", "math_12", "phy_12"))
                    AcademicStream.INTER_ICS_STAT -> base.addAll(listOf("cs_12", "math_12", "stat_12"))
                    else -> base.addAll(listOf("phy_12", "chem_12", "math_12"))
                }
                base
            }
        }
        return allowedIds.mapNotNull { catalogById[it] }
    }

    fun findSubject(subjectId: String): CurriculumSubject? = catalogById[subjectId]

    private fun ch(id: String, num: Int, title: String, vararg topics: String): CurriculumChapter =
        CurriculumChapter(
            id = id,
            number = num,
            title = title,
            topics = topics.mapIndexed { idx, t ->
                CurriculumTopic(id = "${id}_t${idx + 1}", title = t)
            }
        )

    private fun subj(
        id: String,
        name: String,
        category: String,
        vararg chapters: CurriculumChapter
    ) = CurriculumSubject(id, name, category, chapters.toList())

    private val allSubjects: List<CurriculumSubject> = listOf(
        // ==================== CLASS 9 ====================
        subj("phy_9", "Physics", "Elective",
            ch("phy9_1", 1, "Physical Quantities & Measurement", "Physical Quantities & SI Units", "Vernier Calipers & Screw Gauge", "Significant Figures & Scientific Notation"),
            ch("phy9_2", 2, "Kinematics", "Rest, Motion & Scalars/Vectors", "Equations of Motion", "Distance-Time & Speed-Time Graphs"),
            ch("phy9_3", 3, "Dynamics", "Newton's Laws of Motion", "Momentum & Law of Conservation", "Friction & Centripetal Force"),
            ch("phy9_4", 4, "Turning Effect of Forces", "Resolution of Forces", "Torque & Principle of Moments", "Equilibrium & Center of Gravity"),
            ch("phy9_5", 5, "Gravitation", "Newton's Law of Gravitation", "Mass of Earth & Variation of g", "Artificial Satellites"),
            ch("phy9_6", 6, "Work and Energy", "Work, Kinetic & Potential Energy", "Interconversion & Conservation of Energy", "Power & Efficiency"),
            ch("phy9_7", 7, "Properties of Matter", "Density & Pressure in Liquids", "Pascal's & Archimedes' Principles", "Hooke's Law & Young's Modulus"),
            ch("phy9_8", 8, "Thermal Properties of Matter", "Specific Heat & Latent Heat", "Thermal Expansion of Solids & Liquids", "Evaporation & Cooling"),
            ch("phy9_9", 9, "Transfer of Heat", "Conduction & Thermal Conductivity", "Convection & Land/Sea Breezes", "Radiation & Greenhouse Effect")
        ),
        subj("chem_9", "Chemistry", "Elective",
            ch("chem9_1", 1, "Fundamentals of Chemistry", "Branches & Basic Definitions", "Empirical & Molecular Formulas", "Mole & Avogadro's Number"),
            ch("chem9_2", 2, "Structure of Atoms", "Rutherford & Bohr Atomic Models", "Electronic Configuration", "Isotopes & Applications"),
            ch("chem9_3", 3, "Periodic Table & Periodicity", "Modern Periodic Law & Groups", "Atomic Radius & Ionization Energy", "Electronegativity & Shielding Effect"),
            ch("chem9_4", 4, "Structure of Molecules", "Ionic & Covalent Bonding", "Coordinate Covalent & Metallic Bonds", "Intermolecular Forces"),
            ch("chem9_5", 5, "Physical States of Matter", "Boyle's & Charles' Laws", "Vapour Pressure & Boiling Point", "Allotropy & Types of Solids"),
            ch("chem9_6", 6, "Solutions", "Saturated & Supersaturated Solutions", "Molarity & Percentage Concentration", "Solubility & Colloids"),
            ch("chem9_7", 7, "Electrochemistry", "Oxidation States & Redox Reactions", "Electrolysis & Galvanic Cells", "Corrosion & Prevention"),
            ch("chem9_8", 8, "Chemical Reactivity", "Alkali & Alkaline Earth Metals", "Halogens & Reactivity Trends", "Noble Metals")
        ),
        subj("bio_9", "Biology", "Elective",
            ch("bio9_1", 1, "Introduction to Biology", "Divisions & Branches of Biology", "Levels of Biological Organization", "Muslim Scientists & Careers"),
            ch("bio9_2", 2, "Solving a Biological Problem", "Biological Method & Hypothesis", "Controlled Experiments & Data Analysis"),
            ch("bio9_3", 3, "Biodiversity", "Taxonomic Hierarchy & Binomial Nomenclature", "Five Kingdom Classification", "Conservation & Endangered Species"),
            ch("bio9_4", 4, "Cells and Tissues", "Light vs Electron Microscopy", "Cell Organelles & Structure", "Passive & Active Transport", "Animal & Plant Tissues"),
            ch("bio9_5", 5, "Cell Cycle", "Mitosis & Significance", "Meiosis & Crossing Over", "Apoptosis & Necrosis"),
            ch("bio9_6", 6, "Enzymes", "Mechanism of Enzyme Action", "Factors Affecting Enzyme Activity", "Lock & Key vs Induced Fit Model"),
            ch("bio9_7", 7, "Bioenergetics", "ATP as Energy Currency", "Photosynthesis Light & Dark Reactions", "Aerobic & Anaerobic Respiration"),
            ch("bio9_8", 8, "Nutrition", "Mineral Nutrition in Plants", "Human Digestive System", "Balanced Diet & Malnutrition"),
            ch("bio9_9", 9, "Transport", "Transpiration & Translocation", "Human Heart & Blood Circulation", "Blood Groups & Disorders")
        ),
        subj("math_9", "Mathematics", "Elective",
            ch("math9_1", 1, "Matrices & Determinants", "Types of Matrices", "Determinant, Adjoint & Inverse", "Cramer's Rule & Matrix Inversion"),
            ch("math9_2", 2, "Real & Complex Numbers", "Properties of Real Numbers", "Laws of Exponents & Radicals", "Operations on Complex Numbers"),
            ch("math9_3", 3, "Logarithms", "Scientific Notation & Common Log", "Laws of Logarithms", "Antilogarithm Applications"),
            ch("math9_4", 4, "Algebraic Expressions", "Algebraic Formulas", "Surds & Rationalization"),
            ch("math9_5", 5, "Factorization", "Factorization Techniques", "Remainder & Factor Theorems"),
            ch("math9_6", 6, "Linear Equations & Inequalities", "Linear Equations with Absolute Value", "Linear Inequalities"),
            ch("math9_7", 7, "Coordinate Geometry", "Distance Formula", "Collinear Points & Midpoint Formula"),
            ch("math9_8", 8, "Triangles & Parallelograms", "Congruency of Triangles", "Pythagoras Theorem & Applications")
        ),
        subj("cs_9", "Computer Science", "Elective",
            ch("cs9_1", 1, "Problem Solving", "Problem Solving Steps", "Flowcharts & Algorithms", "Trace Tables & Verification"),
            ch("cs9_2", 2, "Binary System", "Binary, Decimal & Hexadecimal", "Boolean Algebra & Truth Tables", "ASCII & Computer Memory"),
            ch("cs9_3", 3, "Networks", "Network Topologies & Types", "TCP/IP & OSI Layers", "Routing & IPv4 Addressing"),
            ch("cs9_4", 4, "Data and Privacy", "Cybersecurity & Encryption", "Cybercrimes & Ethical Issues"),
            ch("cs9_5", 5, "Designing Website", "HTML Tags & Structure", "Lists, Tables & Hyperlinks")
        ),
        subj("eng_9", "English Compulsory", "Compulsory",
            ch("eng9_1", 1, "Grammar & Sentence Structure", "Parts of Speech & Tenses", "Active & Passive Voice", "Direct & Indirect Narration"),
            ch("eng9_2", 2, "Vocabulary & Comprehension", "Synonyms, Antonyms & Contextual Meaning", "Idioms & Phrasal Verbs"),
            ch("eng9_3", 3, "Prose & Poetry SLOs", "Theme, Central Idea & Figures of Speech", "Reading Comprehension & Inference")
        ),
        subj("urdu_9", "Urdu Compulsory", "Compulsory",
            ch("urdu9_1", 1, "Qawaid-o-Insha (Grammar)", "Ism, Fail, Harf & Murakkabat", "Muhawarat, Zarb-ul-Amsal & Mutaradifat"),
            ch("urdu9_2", 2, "Asnaf-e-Adab (Prose & Poetry)", "Hamd, Naat, Ghazal & Nazm Concepts", "Tashbih, Istiara & Talmih")
        ),
        subj("isl_9", "Islamiyat Compulsory", "Compulsory",
            ch("isl9_1", 1, "Quranic Studies & Hadith", "Selected Surahs & Themes", "Ahadith Nabawi (SAW) & Ethics"),
            ch("isl9_2", 2, "Seerat-un-Nabi (SAW) & Pillars", "Makki & Madani Period Events", "Aqaid & Ibadat")
        ),
        subj("pst_9", "Pakistan Studies", "Compulsory",
            ch("pst9_1", 1, "Ideological Basis of Pakistan", "Two-Nation Theory & Quaid-e-Azam", "Allama Iqbal's Allahabad Address"),
            ch("pst9_2", 2, "Making of Pakistan", "Lahore Resolution 1940", "Partition Plan & Early Challenges"),
            ch("pst9_3", 3, "Land & Environment", "Physiography & Climate of Pakistan", "Natural Resources & Environmental Hazards")
        ),
        subj("quran_9", "Translation of the Holy Quran", "Compulsory",
            ch("qur9_1", 1, "Selected Makki Surahs", "Surah Maryam & Surah Taha Themes", "Key Quranic Vocabulary & Moral Lessons")
        ),

        // ==================== CLASS 10 ====================
        subj("phy_10", "Physics", "Elective",
            ch("phy10_1", 10, "Simple Harmonic Motion & Waves", "Simple Harmonic Motion & Pendulum", "Mechanical & Electromagnetic Waves", "Wave Equation & Ripple Tank"),
            ch("phy10_2", 11, "Sound", "Characteristics of Sound", "Speed of Sound & Echo", "Ultrasound & Audible Frequency Range"),
            ch("phy10_3", 12, "Geometrical Optics", "Reflection & Spherical Mirrors", "Refraction, Snell's Law & Total Internal Reflection", "Lenses, Power & Optical Instruments"),
            ch("phy10_4", 13, "Electrostatics", "Coulomb's Law & Electric Field", "Electric Potential & Capacitors"),
            ch("phy10_5", 14, "Current Electricity", "Ohm's Law & Resistance", "Series & Parallel Circuits", "Joule's Law & Electrical Power"),
            ch("phy10_6", 15, "Electromagnetism", "Magnetic Field of Current", "Force on Conductor & DC Motor", "Electromagnetic Induction & Transformers"),
            ch("phy10_7", 16, "Basic Electronics", "Thermionic Emission & CRO", "Logic Gates & Truth Tables"),
            ch("phy10_8", 17, "Information & Communication Tech", "Components of CBIS", "Transmission of Signals & Optical Fibers"),
            ch("phy10_9", 18, "Atomic & Nuclear Physics", "Radioactivity & Half-Life", "Nuclear Fission & Fusion")
        ),
        subj("chem_10", "Chemistry", "Elective",
            ch("chem10_1", 9, "Chemical Equilibrium", "Reversible Reactions & Dynamic Equilibrium", "Law of Mass Action & Equilibrium Constant Kc"),
            ch("chem10_2", 10, "Acids, Bases and Salts", "Arrhenius, Bronsted-Lowry & Lewis Concepts", "pH Scale & Buffer Indicators", "Preparation & Uses of Salts"),
            ch("chem10_3", 11, "Organic Chemistry", "Classification & Functional Groups", "Homologous Series & Isomerism"),
            ch("chem10_4", 12, "Hydrocarbons", "Alkanes, Alkenes & Alkynes", "Halogenation & Combustion Reactions"),
            ch("chem10_5", 13, "Biochemistry", "Carbohydrates, Proteins & Lipids", "Nucleic Acids & Vitamins"),
            ch("chem10_6", 14, "Environmental Chemistry", "Layers of Atmosphere & Pollutants", "Acid Rain, Ozone Depletion & Water Hardness"),
            ch("chem10_7", 15, "Chemical Industries", "Metallurgy & Solvay Process", "Urea & Petroleum Refining")
        ),
        subj("bio_10", "Biology", "Elective",
            ch("bio10_1", 10, "Gaseous Exchange", "Gaseous Exchange in Plants", "Human Respiratory System & Disorders"),
            ch("bio10_2", 11, "Homeostasis", "Osmoregulation & Thermoregulation", "Human Kidney & Nephron Function"),
            ch("bio10_3", 12, "Coordination and Control", "Nervous System & Neuron Structure", "Human Brain, Eye & Ear", "Endocrine Glands & Hormones"),
            ch("bio10_4", 13, "Support and Movement", "Human Skeleton & Joints", "Muscles & Antagonistic Action"),
            ch("bio10_5", 14, "Reproduction", "Asexual & Sexual Reproduction in Plants", "Pollination & Seed Germination"),
            ch("bio10_6", 15, "Inheritance", "Mendel's Laws of Inheritance", "DNA Replication & Co-dominance"),
            ch("bio10_7", 16, "Man and His Environment", "Ecosystems & Biogeochemical Cycles", "Pollution & Conservation"),
            ch("bio10_8", 17, "Biotechnology", "Genetic Engineering & Recombinant DNA", "Fermentation & Single-Cell Protein"),
            ch("bio10_9", 18, "Pharmacology", "Medicinal Drugs & Antibiotics", "Vaccines & Drug Addiction")
        ),
        subj("math_10", "Mathematics", "Elective",
            ch("math10_1", 1, "Quadratic Equations", "Standard Form & Factorization", "Quadratic Formula & Completing Square"),
            ch("math10_2", 2, "Theory of Quadratic Equations", "Discriminant & Nature of Roots", "Sum & Product of Roots"),
            ch("math10_3", 3, "Variations", "Direct & Inverse Variation", "Componendo-Dividendo Theorem"),
            ch("math10_4", 4, "Partial Fractions", "Proper & Improper Fractions", "Linear & Repeated Quadratic Factors"),
            ch("math10_5", 5, "Sets & Functions", "Operations on Sets & De Morgan's Laws", "Domain, Range & Types of Functions"),
            ch("math10_6", 6, "Basic Statistics", "Mean, Median & Mode", "Variance & Standard Deviation"),
            ch("math10_7", 7, "Trigonometry", "Radian Measure & Sector Area", "Trigonometric Identities & Angles of Elevation")
        ),
        subj("cs_10", "Computer Science", "Elective",
            ch("cs10_1", 1, "Introduction to Programming", "IDE, Variables & Data Types in C", "Constants & Comments"),
            ch("cs10_2", 2, "User Interaction", "printf, scanf & Format Specifiers", "Arithmetic, Relational & Logical Operators"),
            ch("cs10_3", 3, "Conditional Logic", "if, if-else & Nested Conditions", "switch-case Statements"),
            ch("cs10_4", 4, "Data Structure & Loops", "for, while & do-while Loops", "1D Arrays & Indexing"),
            ch("cs10_5", 5, "Functions", "Function Declaration, Definition & Parameters", "Return Values & Modularity")
        ),
        subj("eng_10", "English Compulsory", "Compulsory",
            ch("eng10_1", 1, "Advanced Grammar & Syntax", "Conditionals, Modals & Clauses", "Transitive & Intransitive Verbs"),
            ch("eng10_2", 2, "Comprehension & Literary Devices", "Simile, Metaphor, Personification & Imagery", "Contextual Vocabulary & Precis")
        ),
        subj("urdu_10", "Urdu Compulsory", "Compulsory",
            ch("urdu10_1", 1, "Urdu Grammar & Composition", "Tazkeer-o-Tanees & Wahid Jama", "Mutazad, Mutaradif & Tarkib-e-Nahwi"),
            ch("urdu10_2", 2, "Asnaf-e-Sukhan", "Ghazal, Rubai, Qita & Marsiya Rules")
        ),
        subj("isl_10", "Islamiyat Compulsory", "Compulsory",
            ch("isl10_1", 1, "Quranic Verses & Hadith", "Social Justice, Brotherhood & Huqooq-ul-Ibad", "Family & Civic Responsibilities in Islam")
        ),
        subj("pst_10", "Pakistan Studies", "Compulsory",
            ch("pst10_1", 1, "History of Pakistan", "Constitutional Milestones 1956–1973", "Foreign Policy & Neighbors"),
            ch("pst10_2", 2, "Economic Development", "Agriculture, Industry & CPEC", "Population, Literacy & Social Welfare")
        ),
        subj("quran_10", "Translation of the Holy Quran", "Compulsory",
            ch("qur10_1", 1, "Selected Surahs Class 10", "Surah Al-An'am & Surah Al-A'raf Themes", "Core Ethical Commands & Vocabulary")
        ),

        // ==================== CLASS 11 ====================
        subj("phy_11", "Physics", "Elective",
            ch("phy11_1", 1, "Measurements", "SI Base & Derived Units", "Errors, Uncertainties & Dimensional Analysis"),
            ch("phy11_2", 2, "Vectors & Equilibrium", "Vector Addition by Rectangular Components", "Scalar & Vector Product", "Torque & Conditions of Equilibrium"),
            ch("phy11_3", 3, "Motion and Force", "Projectile Motion", "Impulse & Elastic/Inelastic Collisions", "Rocket Propulsion"),
            ch("phy11_4", 4, "Work and Energy", "Work Done by Variable Force", "Absolute Potential Energy & Escape Velocity"),
            ch("phy11_5", 5, "Circular & Rotational Motion", "Centripetal Force & Moment of Inertia", "Angular Momentum & Geostationary Orbits"),
            ch("phy11_6", 6, "Fluid Dynamics", "Stokes' Law & Terminal Velocity", "Equation of Continuity & Bernoulli's Equation"),
            ch("phy11_7", 7, "Oscillations & Waves", "SHM Phase & Resonance", "Doppler Effect & Stationary Waves"),
            ch("phy11_8", 8, "Physical Optics", "Young's Double Slit Interference", "Diffraction Grating & Polarization"),
            ch("phy11_9", 9, "Thermodynamics", "First Law of Thermodynamics & Cp - Cv = R", "Carnot Engine & Entropy")
        ),
        subj("chem_11", "Chemistry", "Elective",
            ch("chem11_1", 1, "Stoichiometry", "Limiting Reactant & Percentage Yield", "Molar Volume & Stoichiometric Calculations"),
            ch("chem11_2", 2, "Atomic Structure", "Quantum Numbers & Orbitals", "Aufbau, Pauli & Hund's Rules", "Hydrogen Spectrum"),
            ch("chem11_3", 3, "Theories of Covalent Bonding", "VSEPR Theory & Molecular Shapes", "Hybridization (sp, sp2, sp3) & MOT"),
            ch("chem11_4", 4, "States of Matter: Gases", "Ideal Gas Equation & Dalton's Law", "Graham's Law & Real Gas Deviations"),
            ch("chem11_5", 5, "Chemical Energetics", "Enthalpy Changes & Hess's Law", "Born-Haber Cycle"),
            ch("chem11_6", 6, "Chemical Equilibrium", "Kp, Kc & Le Chatelier's Principle", "Solubility Product (Ksp) & Common Ion Effect"),
            ch("chem11_7", 7, "Reaction Kinetics", "Rate Law, Order of Reaction & Half-Life", "Activation Energy & Arrhenius Equation"),
            ch("chem11_8", 8, "Electrochemistry", "Standard Electrode Potential", "Electrochemical Series & Batteries")
        ),
        subj("bio_11", "Biology", "Elective",
            ch("bio11_1", 1, "Cell Structure & Function", "Cell Fractionation & Ultrastructure", "Fluid Mosaic Model of Plasma Membrane"),
            ch("bio11_2", 2, "Biological Molecules", "Monosaccharides, Disaccharides & Polysaccharides", "Protein Structure Levels & Lipids", "DNA vs RNA Nucleotides"),
            ch("bio11_3", 3, "Enzymes", "Enzyme Kinetics & Feedback Inhibition", "Competitive vs Non-Competitive Inhibition"),
            ch("bio11_4", 4, "Bioenergetics", "Non-Cyclic & Cyclic Photophosphorylation", "Calvin Cycle, Glycolysis & Krebs Cycle"),
            ch("bio11_5", 5, "Acellular Life", "Structure & Classification of Viruses", "Bacteriophage Lytic/Lysogenic Cycle & HIV"),
            ch("bio11_6", 6, "Prokaryotes", "Bacterial Structure & Gram Staining", "Bacterial Nutrition & Control"),
            ch("bio11_7", 7, "Immunity", "First, Second & Third Lines of Defense", "Antibodies, T-Cells & B-Cells")
        ),
        subj("math_11", "Mathematics", "Elective",
            ch("math11_1", 1, "Complex Numbers", "Argand Diagram & Polar Form", "De Moivre's Theorem"),
            ch("math11_2", 2, "Matrices & Determinants", "Echelon & Reduced Echelon Form", "Rank & Consistency of Linear Systems"),
            ch("math11_3", 3, "Vectors", "Vectors in 3D Space", "Scalar Triple Product"),
            ch("math11_4", 4, "Sequences & Series", "Arithmetic, Geometric & Harmonic Progressions", "Sum of Infinite Geometric Series"),
            ch("math11_5", 5, "Permutations, Combinations & Probability", "Counting Principles & Factorial Identities", "Probability Laws & Conditional Probability"),
            ch("math11_6", 6, "Mathematical Induction & Binomial", "Principle of Mathematical Induction", "Binomial Theorem & Middle Term"),
            ch("math11_7", 7, "Trigonometric Identities & Graphs", "Sum-to-Product Formulas", "Inverse Trigonometric Functions & Equations")
        ),
        subj("cs_11", "Computer Science", "Elective",
            ch("cs11_1", 1, "Overview of Computer Systems", "Hardware Architecture & Bus System", "Primary & Secondary Memory Hierarchy"),
            ch("cs11_2", 2, "Digital Logic & Gates", "Boolean Laws & De Morgan's Theorems", "Half Adder, Full Adder & Karnaugh Maps"),
            ch("cs11_3", 3, "Operating Systems", "Process States & CPU Scheduling", "Memory Management & Deadlocks"),
            ch("cs11_4", 4, "Data Communication & Networks", "Transmission Modes & Modulation", "OSI Model & Network Protocols"),
            ch("cs11_5", 5, "Database Fundamentals", "Relational Model, Keys & Normalization", "ER Diagrams & SQL Basics")
        ),
        subj("stat_11", "Statistics", "Elective",
            ch("stat11_1", 1, "Introduction & Presentation of Data", "Types of Variables & Frequency Distributions", "Histograms & Ogives"),
            ch("stat11_2", 2, "Measures of Central Tendency & Dispersion", "Weighted Mean, Quartiles & Percentiles", "Standard Deviation, Variance & Coefficient of Variation"),
            ch("stat11_3", 3, "Index Numbers & Probability", "Laspeyres & Paasche Index Numbers", "Addition & Multiplication Theorems of Probability")
        ),
        subj("eng_11", "English Compulsory", "Compulsory",
            ch("eng11_1", 1, "HSSC-I Grammar & Syntax", "Phrases, Clauses & Sentence Synthesis", "Prepositions & Subject-Verb Agreement"),
            ch("eng11_2", 2, "Literary Comprehension", "Characterization, Tone, Irony & Poetic Devices", "Critical Reading & Inference")
        ),
        subj("urdu_11", "Urdu Compulsory", "Compulsory",
            ch("urdu11_1", 1, "HSSC-I Qawaid", "Ilm-e-Bayan (Tashbih, Istiara, Kinaya)", "Ilm-e-Badi & Poetic Meter Basics")
        ),
        subj("isl_11", "Islamiyat Compulsory", "Compulsory",
            ch("isl11_1", 1, "HSSC-I Islamic Studies", "Revelation & Preservation of Holy Quran", "Islamic Economic & Judicial Principles")
        ),
        subj("quran_11", "Translation of the Holy Quran", "Compulsory",
            ch("qur11_1", 1, "Selected Surahs Class 11", "Surah Al-Baqarah Selected Rukus", "Surah Aal-e-Imran Key Directives")
        ),

        // ==================== CLASS 12 ====================
        subj("phy_12", "Physics", "Elective",
            ch("phy12_1", 12, "Electrostatics", "Gauss's Law & Applications", "Capacitors with Dielectric & Energy Density"),
            ch("phy12_2", 13, "Current Electricity", "Kirchhoff's Rules & Wheatstone Bridge", "Potentiometer & Internal Resistance"),
            ch("phy12_3", 14, "Electromagnetism", "Ampere's Law & Solenoid", "Lorentz Force & e/m of Electron", "Galvanometer, Ammeter & Voltmeter"),
            ch("phy12_4", 15, "Electromagnetic Induction", "Faraday's Law & Lenz's Law", "Self & Mutual Inductance, AC Generator"),
            ch("phy12_5", 16, "Alternating Current", "RMS Values & Phase Lag/Lead", "RLC Series Resonance & Three-Phase Supply"),
            ch("phy12_6", 17, "Physics of Solids", "Energy Band Theory & Semiconductors", "Magnetic Domains & Superconductors"),
            ch("phy12_7", 18, "Electronics", "PN Junction, Rectification & Transistors", "Operational Amplifier (Op-Amp) & Logic Gates"),
            ch("phy12_8", 19, "Dawn of Modern Physics", "Photoelectric Effect & Compton Scattering", "de Broglie Wavelength & Uncertainty Principle"),
            ch("phy12_9", 20, "Atomic Spectra & Nuclear Physics", "Bohr Model & X-Ray Production", "Laser Action, Mass Defect & Binding Energy")
        ),
        subj("chem_12", "Chemistry", "Elective",
            ch("chem12_1", 13, "s- and p-Block Elements", "Trends in Period 3 Oxides & Chlorides", "Group IA, IIA & VIIA Chemistry"),
            ch("chem12_2", 14, "d- and f-Block Elements", "Transition Metal Oxidation States & Color", "Coordination Complexes & Ligands"),
            ch("chem12_3", 15, "Organic Compounds & Hydrocarbons", "Functional Groups & IUPAC Nomenclature", "Electrophilic Addition & Aromatic Substitution"),
            ch("chem12_4", 16, "Alkyl Halides & Amines", "SN1 vs SN2 Mechanisms", "E1 vs E2 Elimination & Grignard Reagents"),
            ch("chem12_5", 17, "Alcohols, Phenols & Ethers", "Acidity of Phenol vs Alcohols", "Lucas Test & Oxidation of Alcohols"),
            ch("chem12_6", 18, "Aldehydes, Ketones & Carboxylic Acids", "Nucleophilic Addition & Aldol Condensation", "Tollen's & Fehling's Tests, Esterification"),
            ch("chem12_7", 19, "Biochemistry & Analytical Chemistry", "Enzymes, Polymers & Spectroscopy Basics", "IR, UV-Vis & Mass Spectrometry")
        ),
        subj("bio_12", "Biology", "Elective",
            ch("bio12_1", 14, "Respiration & Homeostasis", "Bohr Effect & Hemoglobin Dissociation", "Counter-Current Multiplier in Nephron"),
            ch("bio12_2", 15, "Support & Movement", "Sarcomere & Sliding Filament Model", "Bone Repair & Joint Disorders"),
            ch("bio12_3", 16, "Nervous & Chemical Coordination", "Resting & Action Potential (Saltatory Conduction)", "Hypothalamus-Pituitary Feedback Axis"),
            ch("bio12_4", 17, "Reproduction & Development", "Gametogenesis & Menstrual Cycle", "Cleavage, Gastrulation & Embryonic Induction"),
            ch("bio12_5", 18, "Inheritance & Chromosomes", "Linkage, Crossing Over & Sex-Linked Traits", "Central Dogma: Transcription & Translation"),
            ch("bio12_6", 19, "Evolution & Biotechnology", "Hardy-Weinberg Principle & Natural Selection", "PCR, Gel Electrophoresis & DNA Sequencing")
        ),
        subj("math_12", "Mathematics", "Elective",
            ch("math12_1", 1, "Functions and Limits", "Domain, Range & Types of Functions", "Limits, Sandwich Theorem & Continuity"),
            ch("math12_2", 2, "Differentiation", "Product, Quotient & Chain Rules", "Derivatives of Trig, Exp & Log Functions", "Maxima, Minima & Taylor Series"),
            ch("math12_3", 3, "Integration", "Integration by Substitution & Parts", "Partial Fraction Integration & Definite Integrals", "Area Under Curves"),
            ch("math12_4", 4, "Introduction to Analytic Geometry", "Slope & Equations of Straight Line", "Angle Between Lines & Homogeneous Equations"),
            ch("math12_5", 5, "Linear Inequalities & Programming", "Feasible Region & Corner Points", "Optimization Problems"),
            ch("math12_6", 6, "Conic Sections", "Circle Equation & Tangents", "Parabola, Ellipse & Hyperbola Standard Forms"),
            ch("math12_7", 7, "Differential Equations", "Separable Differential Equations", "First-Order Applications")
        ),
        subj("cs_12", "Computer Science", "Elective",
            ch("cs12_1", 1, "C++ / Python Programming Fundamentals", "Control Structures & Functions", "Recursion & Scope Rules"),
            ch("cs12_2", 2, "Object-Oriented Programming", "Classes, Objects & Constructors", "Inheritance, Polymorphism & Encapsulation"),
            ch("cs12_3", 3, "Data Structures & Algorithms", "Stacks, Queues & Linked Lists", "Searching & Sorting Complexity"),
            ch("cs12_4", 4, "File Handling & Databases", "Sequential & Random File Operations", "Relational Queries & Data Integrity")
        ),
        subj("stat_12", "Statistics", "Elective",
            ch("stat12_1", 1, "Normal Distribution", "Properties of Normal Curve & Z-Scores", "Standard Normal Area Calculations"),
            ch("stat12_2", 2, "Sampling & Estimation", "Probability Sampling Techniques", "Confidence Intervals & Standard Error"),
            ch("stat12_3", 3, "Hypothesis Testing & Regression", "Null/Alternative Hypothesis, t-Test & Chi-Square", "Simple Linear Regression & Correlation")
        ),
        subj("eng_12", "English Compulsory", "Compulsory",
            ch("eng12_1", 1, "HSSC-II Grammar & Academic Writing", "Complex Sentences, Modifiers & Parallelism", "Essay Cohesion & Analytical Reading"),
            ch("eng12_2", 2, "Literature & Critical Analysis", "Modern Prose, Drama & Poetry Interpretation", "Contextual Vocabulary & Rhetoric")
        ),
        subj("urdu_12", "Urdu Compulsory", "Compulsory",
            ch("urdu12_1", 1, "HSSC-II Qawaid & Literature", "Afsana, Khaka, Mazmoon & Ghazal Analysis", "Imdadi Afaal & Murakkab Sentences")
        ),
        subj("pst_12", "Pakistan Studies", "Compulsory",
            ch("pst12_1", 1, "Genesis & Ideology of Pakistan", "Constitutional Evolution & 1973 Amendments", "Administrative Structure & Federalism"),
            ch("pst12_2", 2, "Pakistan in Global Affairs", "Foreign Policy, UN, OIC & Regional Ties", "Economic Planning, Energy & National Integration")
        ),
        subj("quran_12", "Translation of the Holy Quran", "Compulsory",
            ch("qur12_1", 1, "Selected Surahs Class 12", "Surah Al-Nisa & Surah Al-Maidah Themes", "Social Law, Justice & Quranic Vocabulary")
        )
    )

    private val catalogById: Map<String, CurriculumSubject> = allSubjects.associateBy { it.id }
}
