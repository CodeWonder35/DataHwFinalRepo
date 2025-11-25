public class HashTable<T> {

    private int TABLE_SIZE = 5003;
    private int size = 0;
    private double loadFactor;
    private long collisionCount = 0;
    private boolean usePAF = true;


    private HashEntry<T>[] table;
    private boolean useDoubleHashing = false;

    //asal mı değil mi
    private boolean isPrime(int n) {
        if (n <= 1) return false;
        if (n <= 3) return true;
        if (n % 2 == 0 || n % 3 == 0) return false;
        for (int i = 5; i * i <= n; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) return false;
        }
        return true;
    }

    //table sizeı genişletmek için kullanacağız
    private int nextPrime(int n) {
        while (!isPrime(n)) n++;
        return n;
    }

    @SuppressWarnings("unchecked")
    public HashTable(double loadFactor,int initialCapacity) {
        this.loadFactor = loadFactor;
        this.TABLE_SIZE = nextPrime(initialCapacity);
        table = (HashEntry<T>[]) new HashEntry<?>[TABLE_SIZE];
    }

    @SuppressWarnings("unchecked")

    //eğer değerler belirtilmezse bu değerlerle hashtable oluşturulacak
    public HashTable() {
        this(0.5, 10007);
    }

    //hashtable'ın boyutunu değiştirmek için load factoru 0.5 olan hashtable oluşturur
    public HashTable(int size) {
        this(0.5, size);  // default: 0.5 load factor
    }

    //eğer loadfactor belirlediğimiz değeri geçerse rehash
    private void checkLoadFactor() {
        if ((double) size / TABLE_SIZE >= loadFactor) {
            rehash();
        }
    }

    @SuppressWarnings("unchecked")
    //tablo boyutunu 2 katına çıkarıp asal olmasını sağlar
    private void rehash() {
        int oldSize = TABLE_SIZE;
        TABLE_SIZE = nextPrime(TABLE_SIZE * 2);

        HashEntry<T>[] oldTable = table;
        table = new HashEntry[TABLE_SIZE];
        size = 0;

        for (int i = 0; i < oldSize; i++) {
            if (oldTable[i] != null) {
                put(oldTable[i].getKey(), oldTable[i].getValue());
            }
        }
    }

    //süre çok uzun olduğu için bir sonraki methodda prime number ile çarpılmış hali var onu kullanıyoruz
    // SSF
    /*public int SSF(String key) {
        //key = key.toLowerCase();
        int sum = 0;
        for (int i = 0; i < key.length(); i++) {
            sum += key.charAt(i);
        }
        return Math.abs(sum % TABLE_SIZE);
    }*/

    //SSF
    public int SSF(String key) {
        int sum = 0;
        int weight = 1;

        for (int i = 0; i < key.length(); i++) {
            sum += key.charAt(i) * weight;
            weight = (weight * 31 ) % TABLE_SIZE;  // ağırlık artışı
        }

        return Math.abs(sum % TABLE_SIZE);
    }

    // PAF
    public int PAF(String key) {
        key = key.toLowerCase();
        long hash = 0;
        int z = 33;

        for (int i = 0; i < key.length(); i++) {
            hash = (hash * z + key.charAt(i));
            hash %= TABLE_SIZE;
        }

        return (int) (hash & 0x7FFFFFFF); //her zaman pozitif olması için
    }


    // LP
    private int findIndexLP(String key, int hash) {
        int index = hash;
        while (true) {
            if (table[index] == null || table[index].getKey().equals(key))
                return index;

            collisionCount++;

            index = (index + 1) % TABLE_SIZE;
        }
    }

    // DH
    private int secondHash(String key) {
        int step;

        if (usePAF) {  // Eğer PAF kullanıyorsak
            int q = TABLE_SIZE - 2;
            int k = PAF(key);  // PAF hash fonksiyonu
            step = q - (k % q);
        } else {  // Eğer SSF kullanıyorsak
            int q = TABLE_SIZE - 2;
            int k = PAF(key);  // SSF hash fonksiyonu
            step = q - (k % q);
        }

        if (step == 0) step = 1;  // Adım sıfır olamaz, 1 olmalı
        return step;
    }


    private int findIndexDH(String key, int hash) {
        int step = secondHash(key);
        int index = hash;
        while (true) {
            if (table[index] == null || table[index].getKey().equals(key))
                return index;

            collisionCount++;

            index = (index + step) % TABLE_SIZE;
        }
    }

    // veriyi koymak için
    public void put(String key, T value) {
        checkLoadFactor();

        int hash = usePAF ? PAF(key) : SSF(key);

        int index = useDoubleHashing ? findIndexDH(key, hash) : findIndexLP(key, hash);

        if (table[index] == null) {
            table[index] = new HashEntry<>(key, value);
            size++;
        } else {
            table[index].setValue(value);
        }
    }

    // veriyi koymak için
    public T get(String key) {
        int hash = usePAF ? PAF(key) : SSF(key);

        int index = hash;

        if (useDoubleHashing) {
            int step = secondHash(key);
            while (table[index] != null) {
                if (table[index].getKey().equals(key))
                    return table[index].getValue();
                index = (index + step) % TABLE_SIZE;
            }
        } else {
            while (table[index] != null) {
                if (table[index].getKey().equals(key))
                    return table[index].getValue();
                index = (index + 1) % TABLE_SIZE;
            }
        }

        return null;
    }

    //hash table'daki bütün keyleri döndürür
    public String[] getAllKeys() {
        String[] keys = new String[size];
        int idx = 0;

        for (int i = 0; i < TABLE_SIZE; i++) {
            if (table[i] != null) {
                keys[idx++] = table[i].getKey();
            }
        }
        return keys;
    }

    //paf kullan
    public void setUsePAF(boolean flag){this.usePAF = flag;}

    //double hashing kullan
    public void setDoubleHashing(boolean flag) {
        this.useDoubleHashing = flag;
    }

    //collision sayısını saymak için
    public long getCollisionCount() {
        return collisionCount;
    }
    //collision sayısını resetlemek için
    public void resetCollisionCount() {
        collisionCount = 0;
    }


}
