package com.aile.reklamkalkani;

import java.io.BufferedReader;
import java.io.StringReader;



/** Android'siz saf mantık testleri: java ile çalıştırılır (test.sh). */
public class TestCalistir {
    private static int hata = 0;

    public static void main(String[] args) throws Exception {
        hostsAyristirma();
        altAlanEslesmesi();
        diskBicimi();
        dnsSorgusu();
        udpYaniti();
        kaynakSecimi();
        if (hata > 0) {
            System.out.println(hata + " TEST BAŞARISIZ");
            System.exit(1);
        }
        System.out.println("TÜM TESTLER GEÇTİ");
    }

    private static void esit(String ad, Object beklenen, Object gercek) {
        boolean tamam = beklenen == null ? gercek == null : beklenen.equals(gercek);
        if (!tamam) {
            hata++;
            System.out.println("HATA " + ad + ": beklenen=" + beklenen + " gerçek=" + gercek);
        }
    }

    private static void kaynakSecimi() {
        String eski = Kaynaklar.KATALOG[0].adres + "\nhttps://ozel.example/liste.txt\n";
        boolean[] secili = new boolean[Kaynaklar.KATALOG.length];
        secili[1] = true;
        String yeni = Kaynaklar.adresMetniKur(eski, secili);
        esit("özel adres korunur", true, yeni.contains("https://ozel.example/liste.txt"));
        esit("seçilmeyen çıkar", false, yeni.contains(Kaynaklar.KATALOG[0].adres));
        esit("seçilen eklenir", true, yeni.contains(Kaynaklar.KATALOG[1].adres));
        esit("seçili denetimi", true, Kaynaklar.secili(yeni, Kaynaklar.KATALOG[1]));
        esit("seçili değil denetimi", false, Kaynaklar.secili(yeni, Kaynaklar.KATALOG[0]));
        for (Kaynaklar.Kaynak k : Kaynaklar.KATALOG) {
            esit("https " + k.ad, true, k.adres.startsWith("https://"));
        }
    }

    private static AlanKumesi kumeOlustur(String metin) throws Exception {
        AlanKumesi kume = new AlanKumesi();
        HostsAyristirici.oku(new BufferedReader(new StringReader(metin)), kume);
        kume.sonlandir();
        return kume;
    }

    private static void hostsAyristirma() throws Exception {
        String metin = "# yorum\n127.0.0.1 localhost\n0.0.0.0 0.0.0.0\n"
            + "0.0.0.0 Ads.Example.com # sonda yorum\n127.0.0.1 a.test b.test\n"
            + "duz.liste.net\nduz.liste.net\n! adblock yorumu\n::1 ip6-localhost\n0.0.0.0 gecersiz_ad!\n";
        AlanKumesi kume = kumeOlustur(metin);
        esit("hosts boyut (yinelenen tek)", 4, kume.boyut());
        for (String ad : new String[] {"ads.example.com", "a.test", "b.test", "duz.liste.net"}) {
            esit("hosts içerir " + ad, true, kume.icerir(ad));
        }
        esit("localhost yok", false, kume.icerir("localhost"));
        esit("geçersiz yok", false, kume.icerir("gecersiz_ad!"));

        String adguard = "! Başlık\n||Reklam.Example.org^\n||x.net^$important\n@@||izinli.com^\n"
            + "||joker*.com^\n/^regex/\n||ipsiz.com\n";
        AlanKumesi adguardKume = kumeOlustur(adguard);
        esit("adguard boyut", 3, adguardKume.boyut());
        esit("adguard engel", true, adguardKume.icerir("reklam.example.org"));
        esit("adguard important", true, adguardKume.icerir("x.net"));
        esit("adguard istisna", true, adguardKume.icerir("@@izinli.com"));

        AlanKumesi degistiricili = kumeOlustur("||a.com^$client=1.2.3.4\n@@||b.com^$dnstype=A\n");
        esit("değiştiricili kurallar atlanır", 0, degistiricili.boyut());

        AlanKumesi istisnaliste = kumeOlustur("reklam.com\n@@izinli.reklam.com\n");
        esit("istisna alt alanı açar", false, HostsAyristirici.engelli(istisnaliste, "izinli.reklam.com"));
        esit("istisna kapsamı", false, HostsAyristirici.engelli(istisnaliste, "x.izinli.reklam.com"));
        esit("istisna dışı engelli", true, HostsAyristirici.engelli(istisnaliste, "diger.reklam.com"));
    }

    private static void altAlanEslesmesi() throws Exception {
        AlanKumesi liste = kumeOlustur("reklam.com\n");
        esit("tam eşleşme", true, HostsAyristirici.engelli(liste, "reklam.com"));
        esit("alt alan", true, HostsAyristirici.engelli(liste, "x.y.reklam.com"));
        esit("benzer ad", false, HostsAyristirici.engelli(liste, "notreklam.com"));
        esit("tld", false, HostsAyristirici.engelli(liste, "com"));
    }

    private static void diskBicimi() throws Exception {
        AlanKumesi kume = kumeOlustur("b.test\na.test\n@@c.test\n");
        java.io.ByteArrayOutputStream cikis = new java.io.ByteArrayOutputStream();
        kume.yaz(cikis);
        byte[] bayt = cikis.toByteArray();
        esit("disk bayt sayısı", 3 * 8, bayt.length);
        AlanKumesi geri = AlanKumesi.oku(new java.io.ByteArrayInputStream(bayt), bayt.length);
        esit("geri okunan boyut", 3, geri.boyut());
        esit("geri okunan içerik", true, geri.icerir("a.test") && geri.icerir("@@c.test"));
        esit("geri okunan yok", false, geri.icerir("z.test"));
        boolean bozukHata = false;
        try {
            AlanKumesi.oku(new java.io.ByteArrayInputStream(new byte[4]), 8);
        } catch (java.io.IOException e) {
            bozukHata = true;
        }
        esit("bozuk dosya hata verir", true, bozukHata);
    }

    private static byte[] dnsSorgusuUret(String ad) {
        byte[] b = new byte[512];
        b[0] = 0x12;
        b[1] = 0x34;
        b[2] = 0x01; // RD
        b[5] = 1;    // QDCOUNT
        int k = 12;
        for (String etiket : ad.split("\\.")) {
            b[k++] = (byte) etiket.length();
            for (char ch : etiket.toCharArray()) {
                b[k++] = (byte) ch;
            }
        }
        b[k++] = 0;
        b[k++] = 0;
        b[k++] = 1; // A
        b[k++] = 0;
        b[k++] = 1; // IN
        byte[] sonuc = new byte[k];
        System.arraycopy(b, 0, sonuc, 0, k);
        return sonuc;
    }

    private static void dnsSorgusu() {
        byte[] q = dnsSorgusuUret("Ads.Example.COM");
        esit("sorgu adı", "ads.example.com", DnsPaketi.sorguAdi(q, 0, q.length));
        esit("sorgu uzunluğu", q.length, DnsPaketi.sorguUzunlugu(q, 0, q.length));
        byte[] y = DnsPaketi.engelYaniti(q, 0, q.length);
        esit("yanıt kimliği", q[0], y[0]);
        esit("yanıt QR", true, (y[2] & 0x80) != 0);
        esit("yanıt RCODE", 3, y[3] & 0x0f);
        esit("kısa paket", null, DnsPaketi.sorguAdi(new byte[5], 0, 5));
        byte[] bozuk = q.clone();
        bozuk[12] = (byte) 0xC0; // sorguda sıkıştırma işaretçisi geçersiz
        esit("işaretçi reddi", null, DnsPaketi.sorguAdi(bozuk, 0, bozuk.length));
    }

    private static void udpYaniti() {
        byte[] dns = dnsSorgusuUret("a.b.com");
        int toplam = 20 + 8 + dns.length;
        byte[] p = new byte[toplam];
        p[0] = 0x45;
        p[2] = (byte) (toplam >> 8);
        p[3] = (byte) toplam;
        p[8] = 64;
        p[9] = 17;
        p[12] = 10; p[13] = 111; p[14] = (byte) 222; p[15] = 1;   // kaynak
        p[16] = 10; p[17] = 111; p[18] = (byte) 222; p[19] = 2;   // hedef
        p[20] = (byte) 0xC3; p[21] = 0x50;                         // kaynak port 50000
        p[22] = 0; p[23] = 53;
        int udp = 8 + dns.length;
        p[24] = (byte) (udp >> 8);
        p[25] = (byte) udp;
        System.arraycopy(dns, 0, p, 28, dns.length);

        byte[] hedef = {10, 111, (byte) 222, 2};
        int ihl = UdpPaketi.dnsSorgusuBaslikUzunlugu(p, p.length, hedef);
        esit("ihl", 20, ihl);
        esit("yük uzunluğu", dns.length, UdpPaketi.yukUzunlugu(p, p.length, ihl));
        byte[] yanlisHedef = {8, 8, 8, 8};
        esit("yanlış hedef", -1, UdpPaketi.dnsSorgusuBaslikUzunlugu(p, p.length, yanlisHedef));

        byte[] r = UdpPaketi.yanit(p, ihl, dns, dns.length);
        esit("yanıt kaynak ip", 2, r[15] & 0xff);
        esit("yanıt hedef ip", 1, r[19] & 0xff);
        esit("yanıt hedef port", 0xC350, ((r[22] & 0xff) << 8) | (r[23] & 0xff));
        esit("yanıt kaynak port", 53, ((r[20] & 0xff) << 8) | (r[21] & 0xff));
        esit("ip sağlaması", 0, UdpPaketi.ipSaglama(r, ihl)); // doğru sağlama toplamı 0'a tamamlar
    }
}
