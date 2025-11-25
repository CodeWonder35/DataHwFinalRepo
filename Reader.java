import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class Reader {

    private HashTable<Article> articleMap;      // Article ID → Article
    HashTable<HashTable<Integer>> indexMap;
    private HashTable<Boolean> stopWords = new HashTable<>();

    private String csvPath = "src//CNN_Articels.csv";
    private String stopWordsPath = "src//stop_words_en.txt";
    private String delimitersPath = "src//delimiters.txt";

    private String DELIMITERS = "";

    public Reader(HashTable<Article> articleMap, HashTable<HashTable<Integer>> indexMap) {
        this.articleMap = articleMap;
        this.indexMap = indexMap;

        loadStopWords();
        loadDelimiters();
    }

    // stopwordslerin ne olduklarını okumak için
    private void loadStopWords() {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(stopWordsPath), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                String w = line.trim().toLowerCase();
                if (!w.isEmpty()) {
                    stopWords.put(w, true);
                }
            }

        } catch (Exception e) {
            System.out.println("Stop words yüklenirken hata: " + e.getMessage());
        }
    }


    // delimitersları txt dosyasından yüklemek için
    private void loadDelimiters() {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(delimitersPath), StandardCharsets.UTF_8))) {

            String line;
            boolean insideString = false;
            StringBuilder currentString = new StringBuilder();

            while ((line = br.readLine()) != null) {
                // her satırı tek tek işle
                for (int i = 0; i < line.length(); i++) {
                    char c = line.charAt(i);

                    if (c == '"') {
                        if (!insideString) {
                            // string başı
                            insideString = true;
                            currentString = new StringBuilder();
                        } else {
                            // String sonu karakterleri sb ye kaydet
                            insideString = false;
                            sb.append(currentString);
                        }
                    } else if (insideString) {

                        //escape karakterleri işleme
                        if (c == '\\' && i + 1 < line.length()) {
                            char next = line.charAt(i + 1);
                            if (next == 'n') {
                                currentString.append('\n');
                                i++;
                            } else if (next == 'r') {
                                currentString.append('\r');
                                i++;
                            } else if (next == '\\') {
                                currentString.append('\\');
                                i++;
                            } else if (next == '"') {
                                currentString.append('"');
                                i++;
                            } else {
                                currentString.append('\\').append(next);
                                i++;
                            }
                        } else {
                            currentString.append(c);
                        }
                    }
                }
            }

            //sb stringine aktarılan karakterler delimiters değişkenine aktarılır
            DELIMITERS = sb.toString();

        } catch (Exception e) {
            System.out.println("Delimiters yüklenirken hata: " + e.getMessage());
            // Fallback: sabit bir regex kullan
            DELIMITERS = " \\t\\r\\n!\"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~1234567890";
        }
    }

    //csv.txt dosyasından makaleleri alma methodu
    public void loadCSV() {

        // toplam articel sayısı
        int totalArticles = 0;
        try (BufferedReader countReader = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvPath), StandardCharsets.UTF_8))) {

            countReader.readLine(); // header
            while (countReader.readLine() != null) {
                totalArticles++;
            }
        } catch (Exception e) {
            System.out.println("CSV count error: " + e.getMessage());
        }

        int processedArticles = 0;

        long startTime = System.currentTimeMillis();

        // yükleme
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvPath), StandardCharsets.UTF_8))) {

            String line = br.readLine(); // header

            while ((line = br.readLine()) != null) {

                processedArticles++;

                //ne kadar yüklendiğine dair yüzde
                int percent = (processedArticles * 100) / totalArticles;

                // ne kadar yüklendiğine dair süre
                long now = System.currentTimeMillis();
                double seconds = (now - startTime) / 1000.0;

                // süre ve yüzde yazdırma
                System.out.print("\rLoading CSV... " + percent + "%   (" + String.format("%.2f", seconds) + " s)");

                //articelları işleme
                String[] parts = line.split(",(?=([^\"]*\"[^\"]*\")*[^\"]*$)");
                if (parts.length < 11) continue;

                Article article = new Article(
                        parts[0], parts[1], parts[2], parts[3], parts[4],
                        parts[5], parts[6], parts[7], parts[8], parts[9], parts[10]
                );

                articleMap.put(article.getId(), article);

                String combined =
                        article.getHeadline() + " " +
                                article.getDescription() + " " +
                                article.getArticleText();

                String[] words = combined.split("[\\P{L}]+");

                //kelimeleri indexe ekleme
                for (String w : words) {
                    String word = w.trim().toLowerCase();
                    if (word.isEmpty()) continue;
                    if (stopWords.get(word) != null) continue;

                    addWordToIndex(word, article.getId());
                }
            }

        } catch (Exception e) {
            System.out.println( e.getMessage());
        }

        System.out.println();
    }


    //kelimeleri index mape ekleme methodu
    private void addWordToIndex(String word, String articleID) {

        HashTable<Integer> inner = indexMap.get(word);

        if (inner == null) {
            inner = new HashTable<>(503); //23
            indexMap.put(word, inner);
        }

        Integer count = inner.get(articleID);

        if (count == null) {
            inner.put(articleID, 1);
        } else {
            inner.put(articleID, count + 1);
        }
    }


    //kelime aramak için
    public void searchWord(String word) {

        word = word.toLowerCase().trim();

        if (stopWords.get(word) != null) {
            System.out.println("Bu kelime stopword olduğu için aranamıyor.");
            return;
        }

        HashTable<Integer> inner = indexMap.get(word);

        if (inner == null) {
            System.out.println("Bu kelime hiçbir makalede bulunmuyor.");
            return;
        }

        String[] ids = inner.getAllKeys();
        int[] scores = new int[ids.length];

        for (int i = 0; i < ids.length; i++) {
            scores[i] = inner.get(ids[i]);
        }

        // Sort (descending)
        for (int i = 0; i < scores.length - 1; i++) {
            for (int j = i + 1; j < scores.length; j++) {
                if (scores[j] > scores[i]) {
                    int t = scores[i]; scores[i] = scores[j]; scores[j] = t;
                    String ts = ids[i]; ids[i] = ids[j]; ids[j] = ts;
                }
            }
        }

        System.out.println("\n--- TOP 5 RESULTS FOR WORD: " + word + " ---\n");

        int limit = Math.min(5, ids.length);

        for (int i = 0; i < limit; i++) {

            Article a = articleMap.get(ids[i]);

            if (a != null) {
                System.out.println((i + 1) + ". Result (Score = " + scores[i] + ")");
                System.out.println("----------------------------------------");
                System.out.println("ID: " + a.getId());
                System.out.println("Headline: " + a.getHeadline());
                System.out.println("Description: " + a.getDescription());
                System.out.println("Author: " + a.getAuthor());
                System.out.println("URL: " + a.getUrl());
                System.out.println();
            }
        }
    }
    //arama sonuçlarını ekrana yazdırmadan sadece süreyi ölçmek için
    private void searchWordTimer(String word) {
        if (stopWords.get(word) != null) return;

        HashTable<Integer> inner = indexMap.get(word);
        if (inner == null) return;

        String[] ids = inner.getAllKeys();
        for (String id : ids) {
            inner.get(id);
        }
    }


    public double averageSearch(String searchFilePath) {
        long totalTime = 0;
        int count = 0;

        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(searchFilePath)))) {
            String word;
            while ((word = br.readLine()) != null) {

                word = word.trim().toLowerCase();
                if (word.isEmpty()) continue;

                long start = System.nanoTime();
                searchWordTimer(word);     // normal searchWord ama ekrana yazdırmıyor
                long end = System.nanoTime();

                totalTime += (end - start);
                count++;
            }
        }
        catch (Exception e) {
            System.out.println("Benchmark search error: " + e.getMessage());
        }

        if (count == 0) return 0;
        return totalTime / (double) count;   // ns
    }

    /*public long getTotalInnerCollisions() {
        long sum = 0;

        String[] keys = indexMap.getAllKeys();
        if (keys == null) return 0;

        for (String w : keys) {
            HashTable<Integer> inner = indexMap.get(w);
            if (inner != null) {
                sum += inner.getCollisionCount();
            }
        }
        return sum;
    }*/



}

