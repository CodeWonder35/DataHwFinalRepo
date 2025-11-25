import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        matrices();

        Scanner scanner = new Scanner(System.in);

        // hash tabloları
        HashTable<Article> articleMap = new HashTable<>();
        HashTable<HashTable<Integer>> indexMap = new HashTable<>();

        // readerlar
        Reader reader = new Reader(articleMap, indexMap);

        //System.out.println("Loading CSV...");

        // süre başlangıcı
        long start = System.currentTimeMillis();

        reader.loadCSV();

        long end = System.currentTimeMillis();
        // süre bitişi

        System.out.println("CSV Loaded Successfully!");

        System.out.println("Load Time: " + (end - start) + " ms ("
                + ((end - start)/1000.0) + " seconds)\n");

        //menü
        while (true) {
            System.out.println("===== MENU =====");
            System.out.println("1) Search Article by ID");
            System.out.println("2) Search Articles by Word");
            System.out.println("3) Exit");
            System.out.print("Choose: ");

            int choice = -1;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (Exception e) {
                System.out.println("Invalid input!");
                continue;
            }

            //ID ile arama
            if (choice == 1) {

                System.out.print("Enter Article ID: ");
                String id = scanner.nextLine().trim();

                Article a = articleMap.get(id);

                if (a == null) {
                    System.out.println("Article not found.\n");
                } else {
                    System.out.println();
                    a.printArticle();
                }

            //WORD ile arama
            } else if (choice == 2) {

                System.out.print("Enter word to search: ");
                String word = scanner.nextLine().trim().toLowerCase();

                reader.searchWord(word);
                System.out.println();

            //exit
            } else if (choice == 3) {

                System.out.println("Goodbye!");
                break;

            } else {
                System.out.println("Invalid choice.\n");
            }
        }

        scanner.close();
    }


    //Performans matrisi için
    private static void matrices() {

        //Sırasıyla 0.5 ve 0.8 load faktörleri
        //Sırasıyla PAF ve SSF
        //Sırasıyla Linear Probing ve Double Hashing
        double[] loadFactors = {0.5, 0.8};
        String[] hashFuncs = {"PAF","SSF"};
        String[] collisions = {"LP", "DH"};

        System.out.println();
        System.out.println("Load Factor | Hash Function | Collision Handling | Collision Count | Indexing Time(s) | Avg Searching Time(ns)");
        System.out.println("----------- | ------------- | ------------------ | --------------- | ---------------- | ----------------------");

        for (double lf : loadFactors) {
            for (String hf : hashFuncs) {
                for (String col : collisions) {

                    //Load factor ile çarpılmış initial table size
                    //mesela load factor = 0.5 ise initial size = 20000
                    int initialSize = (int)(10000 / lf);

                    //hash table oluşturma
                    HashTable<Article> articleMap = new HashTable<>(lf, initialSize);
                    HashTable<HashTable<Integer>> indexMap = new HashTable<>(lf, initialSize);
                    //reader oluşturma
                    Reader r = new Reader(articleMap, indexMap);

                    // hash fonksiyonu seçimi
                    //sırasıyla aralarında geçiş yapılacak
                    articleMap.setUsePAF(hf.equals("PAF"));
                    indexMap.setUsePAF(hf.equals("PAF"));

                    // collision önlemek için method seçimi
                    boolean useDH = col.equals("DH");
                    articleMap.setDoubleHashing(useDH);
                    indexMap.setDoubleHashing(useDH);

                    // collisionları bir sonraki sayaç için sıfırlama
                    articleMap.resetCollisionCount();
                    indexMap.resetCollisionCount();

                    // indexleme
                    long start = System.currentTimeMillis();
                    r.loadCSV();
                    long end = System.currentTimeMillis();

                    double indexTime = (end - start) / 1000.0;

                    //average search time
                    double avgSearch = r.averageSearch("src//search.txt");

                    // collision sayısı
                    long totalCollisions =indexMap.getCollisionCount() ;
                            /*articleMap.getCollisionCount()
                                    + indexMap.getCollisionCount()
                                    + r.getTotalInnerCollisions();*/

                    System.out.printf("%-11s | %-13s | %-18s | %-15d | %-16.2f | %-22.0f\n",
                           lf, hf, col, totalCollisions, indexTime, avgSearch);
                }
            }
        }
    }



}
