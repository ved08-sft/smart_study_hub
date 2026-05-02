package com.example.smart_study_hub;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SubjectData {
    public static Map<Integer, Map<String, List<String>>> getSubjectMap() {
        Map<Integer, Map<String, List<String>>> semMap = new HashMap<>();

        // Semester 1
        Map<String, List<String>> sem1 = new HashMap<>();
        List<String> common1 = Arrays.asList("Maths", "Physics", "SDF", "Basic Electronics");
        sem1.put("CSE", common1);
        sem1.put("ECE", common1);
        sem1.put("Biotech", common1);
        semMap.put(1, sem1);

        // Semester 2
        Map<String, List<String>> sem2 = new HashMap<>();
        List<String> common2 = Arrays.asList("Maths 2", "Physics 2", "SDF 2", "Basic Electronics 2", "EDE", "Workshop");
        sem2.put("CSE", common2);
        sem2.put("ECE", common2);
        sem2.put("Biotech", common2);
        semMap.put(2, sem2);

        // Semester 3
        Map<String, List<String>> sem3 = new HashMap<>();
        sem3.put("CSE", Arrays.asList("DSA", "Unix", "Java", "DBMS", "Discrete Maths"));
        sem3.put("ECE", Arrays.asList("SNS", "Digital Communications", "Probabilistic Maths", "Analog Electronics"));
        sem3.put("Biotech", Arrays.asList("Systems", "Sensors", "Microchemistry", "Organic Chemistry", "Python"));
        semMap.put(3, sem3);

        // Semester 4
        Map<String, List<String>> sem4 = new HashMap<>();
        sem4.put("CSE", Arrays.asList("DAA", "AIML", "SWE", "DESCO", "CP"));
        sem4.put("ECE", Arrays.asList("Telecommunications", "DSP", "EVS", "CP"));
        sem4.put("Biotech", Arrays.asList("Biology", "Microbiology", "Immunobiology", "Python 2"));
        semMap.put(4, sem4);

        // Semester 5
        Map<String, List<String>> sem5 = new HashMap<>();
        sem5.put("CSE", Arrays.asList("Operating Systems", "Computer Networks", "Web Technologies", "Compiler Design", "Elective 1"));
        sem5.put("ECE", Arrays.asList("VLSI Design", "Microprocessors", "Embedded Systems", "Wireless Communications", "Elective 1"));
        sem5.put("Biotech", Arrays.asList("Biophysics", "Bioinformatics", "Molecular Biology", "Genetics", "Cell Biology", "Bioprocess Engineering", "Elective 1"));
        semMap.put(5, sem5);

        // Semester 6
        Map<String, List<String>> sem6 = new HashMap<>();
        sem6.put("CSE", Arrays.asList("Machine Learning", "Cloud Computing", "Distributed Systems", "Information Security", "Elective 2"));
        sem6.put("ECE", Arrays.asList("Optical Communications", "Signal Processing", "Control Systems", "Power Electronics", "Elective 2"));
        sem6.put("Biotech", Arrays.asList("Proteomics", "Genomics", "Fermentation Technology", "Environmental Biotech", "Elective 2"));
        semMap.put(6, sem6);

        // Semester 7
        Map<String, List<String>> sem7 = new HashMap<>();
        sem7.put("CSE", Arrays.asList("Deep Learning", "Blockchain", "NLP", "Project Phase 1", "Elective 3"));
        sem7.put("ECE", Arrays.asList("5G Networks", "IoT Systems", "Antenna Design", "Project Phase 1", "Elective 3"));
        sem7.put("Biotech", Arrays.asList("Drug Design", "Clinical Research", "Nanobiotechnology", "Project Phase 1", "Elective 3"));
        semMap.put(7, sem7);

        // Semester 8
        Map<String, List<String>> sem8 = new HashMap<>();
        List<String> common8 = Arrays.asList("Project Phase 2", "Industrial Training", "Open Elective", "Seminar");
        sem8.put("CSE", common8);
        sem8.put("ECE", common8);
        sem8.put("Biotech", common8);
        semMap.put(8, sem8);

        return semMap;
    }
}
