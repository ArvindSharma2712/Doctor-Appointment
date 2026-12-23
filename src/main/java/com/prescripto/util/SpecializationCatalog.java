package com.prescripto.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Single centralized mapping of all 44 medical specializations to patient-friendly common names,
 * icons, and legacy/search aliases.
 */
public final class SpecializationCatalog {

    public static final class Entry {
        private final String medicalName;
        private final String commonName;
        private final String icon;
        private final List<String> aliases;

        public Entry(String medicalName, String commonName, String icon, String... aliases) {
            this.medicalName = medicalName;
            this.commonName = commonName;
            this.icon = icon;
            this.aliases = aliases != null ? Arrays.asList(aliases) : Collections.emptyList();
        }

        public String getMedicalName() { return medicalName; }
        public String getCommonName() { return commonName; }
        public String getIcon() { return icon; }
        public List<String> getAliases() { return aliases; }
    }

    private static final List<Entry> ALL_ENTRIES = Collections.unmodifiableList(Arrays.asList(
            new Entry("General Medicine", "General Physician", "\uD83E\uDE7A", "General physician", "General doctor", "Physician"),
            new Entry("Cardiology", "Heart Specialist", "\u2764\uFE0F", "Cardiologist", "Heart doctor"),
            new Entry("Neurology", "Brain & Nerve Specialist", "\uD83E\uDDE0", "Neurologist", "Brain doctor", "Nerve doctor"),
            new Entry("Orthopedics", "Bone & Joint Specialist", "\uD83E\uDDB4", "Orthopedic", "Orthopaedics", "Bone doctor"),
            new Entry("Dermatology", "Skin Specialist", "\uD83E\uDDF4", "Dermatologist", "Skin doctor"),
            new Entry("Pediatrics", "Child Specialist", "\uD83D\uDC76", "Pediatricians", "Pediatrician", "Child doctor", "Kids doctor"),
            new Entry("Gynecology", "Women's Health Specialist", "\uD83D\uDC69\u200D\u2695\uFE0F", "Gynecologist", "Gynaecologist", "Women doctor"),
            new Entry("Ophthalmology", "Eye Specialist", "\uD83D\uDC41\uFE0F", "Ophthalmologist", "Eye doctor"),
            new Entry("ENT", "Ear, Nose & Throat Specialist", "\uD83D\uDC42", "ENT Specialist", "Ear doctor", "Throat doctor"),
            new Entry("Psychiatry", "Mental Health Specialist", "\uD83E\uDDD8", "Psychiatrist", "Mental health"),
            new Entry("Dentistry", "Dental Specialist", "\uD83E\uDDB7", "Dentist", "Tooth doctor", "Teeth"),
            new Entry("Urology", "Urine & Kidney Specialist", "\uD83D\uDCA7", "Urologist"),
            new Entry("Gastroenterology", "Stomach & Digestion Specialist", "\uD83E\uDEC3", "Gastroenterologist", "Stomach doctor", "Digestion"),
            new Entry("Pulmonology", "Lung & Breathing Specialist", "\uD83E\uDEC1", "Pulmonologist", "Lung doctor", "Chest"),
            new Entry("Oncology", "Cancer Specialist", "\uD83C\uDF97\uFE0F", "Oncologist"),
            new Entry("Endocrinology", "Hormone & Diabetes Specialist", "\u2696\uFE0F", "Endocrinologist", "Diabetes", "Thyroid"),
            new Entry("Nephrology", "Kidney Specialist", "\uD83E\uDEC0", "Nephrologist", "Kidney doctor"),
            new Entry("Rheumatology", "Arthritis & Joint Specialist", "\uD83E\uDDB5", "Rheumatologist", "Arthritis"),
            new Entry("Neurosurgery", "Brain & Spine Surgeon", "\uD83E\uDDE0", "Neurosurgeon", "Spine surgeon"),
            new Entry("General Surgery", "General Surgeon", "\uD83C\uDFE5", "Surgeon"),
            new Entry("Plastic Surgery", "Plastic & Reconstructive Surgeon", "\u2728", "Plastic surgeon"),
            new Entry("Anesthesiology", "Anesthesia Specialist", "\uD83D\uDC89", "Anesthesiologist", "Anesthesia"),
            new Entry("Radiology", "Medical Imaging Specialist", "\uD83E\uDE7B", "Radiologist", "X-Ray", "MRI"),
            new Entry("Pathology", "Laboratory & Diagnosis Specialist", "\uD83D\uDD2C", "Pathologist", "Lab"),
            new Entry("Emergency Medicine", "Emergency Doctor", "\uD83D\uDE91", "Emergency"),
            new Entry("Physical Medicine & Rehabilitation", "Rehabilitation Specialist", "\uD83C\uDFCB\uFE0F", "Rehab", "PMR"),
            new Entry("Dietetics & Nutrition", "Diet & Nutrition Specialist", "\uD83E\uDD57", "Dietitian", "Nutritionist", "Diet"),
            new Entry("Hepatology", "Liver Specialist", "\uD83E\uDEC2", "Hepatologist", "Liver doctor"),
            new Entry("Allergy & Immunology", "Allergy Specialist", "\uD83C\uDF3F", "Allergist", "Immunology"),
            new Entry("Hematology", "Blood Specialist", "\uD83E\uDE78", "Hematologist", "Blood doctor"),
            new Entry("Infectious Disease", "Infection Specialist", "\uD83E\uDDA0", "Infection"),
            new Entry("Obstetrics", "Pregnancy & Delivery Specialist", "\uD83E\uDD30", "Obstetrician", "Pregnancy"),
            new Entry("Vascular Surgery", "Blood Vessel Surgeon", "\uD83E\uDE79", "Vascular"),
            new Entry("Cardiothoracic Surgery", "Heart & Chest Surgeon", "\u2764\uFE0F", "Cardiothoracic"),
            new Entry("Pediatric Surgery", "Children's Surgeon", "\uD83E\uDDD2", "Pediatric surgeon"),
            new Entry("Pain Management", "Pain Specialist", "\uD83E\uDEC2", "Pain doctor"),
            new Entry("Physiotherapy", "Physiotherapist", "\uD83E\uDD38", "Physical therapy"),
            new Entry("Clinical Nutrition", "Clinical Nutrition Specialist", "\uD83C\uDF4E", "Clinical diet"),
            new Entry("Sleep Medicine", "Sleep Specialist", "\uD83D\uDE34", "Sleep doctor"),
            new Entry("Sports Medicine", "Sports Injury Specialist", "\u26BD", "Sports doctor"),
            new Entry("Geriatrics", "Elderly Care Specialist", "\uD83D\uDC74", "Geriatrician", "Senior care"),
            new Entry("Neonatology", "Newborn Baby Specialist", "\uD83D\uDC7C", "Neonatologist", "Newborn"),
            new Entry("Critical Care Medicine", "Critical Care Specialist", "\uD83D\uDEA8", "ICU", "Critical care"),
            new Entry("Family Medicine", "Family Doctor", "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67", "Family physician")
    ));

    private static final Map<String, Entry> BY_KEY = new LinkedHashMap<>();

    static {
        for (Entry e : ALL_ENTRIES) {
            BY_KEY.put(normalize(e.getMedicalName()), e);
            BY_KEY.put(normalize(e.getCommonName()), e);
            for (String alias : e.getAliases()) {
                BY_KEY.put(normalize(alias), e);
            }
        }
    }

    private SpecializationCatalog() {}

    public static List<Entry> getAll() {
        return ALL_ENTRIES;
    }

    public static Entry findEntry(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return BY_KEY.get(normalize(value));
    }

    public static String getMedicalName(String dbSpeciality) {
        Entry e = findEntry(dbSpeciality);
        return e != null ? e.getMedicalName() : (dbSpeciality != null ? dbSpeciality.trim() : "");
    }

    public static String getCommonName(String dbSpeciality) {
        Entry e = findEntry(dbSpeciality);
        return e != null ? e.getCommonName() : (dbSpeciality != null ? dbSpeciality.trim() : "");
    }

    /**
     * Returns all possible DB speciality strings (canonical + legacy aliases) for an exact category filter.
     */
    public static List<String> getMatchingDbValuesForCategory(String category) {
        if (category == null || category.trim().isEmpty()) return Collections.emptyList();
        Entry e = findEntry(category);
        if (e == null) {
            return Collections.singletonList(category.trim());
        }
        Set<String> values = new LinkedHashSet<>();
        values.add(e.getMedicalName());
        values.add(e.getCommonName());
        values.addAll(e.getAliases());
        return new ArrayList<>(values);
    }

    /**
     * Returns all DB speciality strings whose medical name, common name, or aliases match a free-text query.
     */
    public static List<String> getMatchingDbValuesForSearch(String query) {
        if (query == null || query.trim().isEmpty()) return Collections.emptyList();
        String q = normalize(query);
        Set<String> values = new LinkedHashSet<>();
        for (Entry e : ALL_ENTRIES) {
            boolean matches = normalize(e.getMedicalName()).contains(q)
                    || normalize(e.getCommonName()).contains(q);
            if (!matches) {
                for (String alias : e.getAliases()) {
                    if (normalize(alias).contains(q) || q.contains(normalize(alias))) {
                        matches = true;
                        break;
                    }
                }
            }
            if (matches) {
                values.add(e.getMedicalName());
                values.add(e.getCommonName());
                values.addAll(e.getAliases());
            }
        }
        return new ArrayList<>(values);
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ENGLISH);
    }
}
