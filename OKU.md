# IKOMT Network Android 1.0.42

Bu paket, `net.ikomt.network` uygulamasının birleştirilmiş Android kaynağıdır. Sürüm adı `1.0.42`, mevcut sürüm kodu `43` ve Gradle hedefi Android SDK 36'dır.

- Test 21'e kadarki açılış, terapist ve danışan girişi, danışan kayıt ve profil ekranları, uygulama içi yasal metinler ve kompakt giriş onayı kaynakta birlikte bulunur. Başarılı girişe kısa bir ping eşlik eder. Sessiz, titreşim ve Rahatsız Etmeyin modlarında ses devre dışı kalır.
- Network tarafındaki Firebase, yoklama ve bildirim kutusu kaynakları dahil edilmiştir. Danışan bildirimleri ayrı bir geliştirme gerektirir.
- Danışan kaydı mevcut Clinic sunucu uçlarını kullanır. Terapist kayıt ekranı hâlâ önizlemedir. Canlı terapist kaydı ve e-posta kodu için sunucu bağlantısı gerekir.
- Danışan uygulamasındaki terapist profilinde, Profilin kendi **Online randevu al** düğmesi mevcut forma kaydırır ve profil bilgilerini getirir. Kartlar fotoğraf, unvan ve konumu kompakt gösterir. Randevu formu, mevcut Clinic hesabından ad ve e-postayı doldurur. Sunucuda uygulama randevu yaması devredeyse doğrulanan talepler uygulama hesabına bağlanır. Clinic yaması ve kurulum adımları arşivdeki `clinic-booking-android` klasöründedir.
- Bir sonraki aşama mobil danışan hesabını terapistin Clinic danışan kaydıyla açık onay üzerinden ilişkilendirmektir. Arşivdeki Clinic beta.45 kodunda randevular `therapist_id` ve `patient_id` ile, danışan kayıtları `therapist_user_id` ile tutuluyor. Mobil oturumun WordPress kullanıcı kimliği için aynı alanlar kullanılmıyor. Onaylı bağlantı kurulunca kişisel randevu, paket ve egzersiz sorguları o bağlantıyla sınırlandırılabilir. Canlı Clinic sürümünü ve şemayı uygulamadan önce doğrulayın.

## Derleme ve kontrol

Yayın derlemesi için SDK 36, Build Tools 36.0.0 ve Gradle yapılandırmasındaki Android Gradle Plugin gerekir. `net.ikomt.network` uygulamasının Firebase `google-services.json` dosyasını `build.gradle` yanına yerleştirin. Yayın veya Play iç test paketi için mevcut imzalama ayarlarını kullanın. Anahtar dosyaları ve Firebase yapılandırması bu arşive dahil edilmedi.

Birleştirilmiş kaynakta Android API 34 ile kaynak bağlama ve Java/DEX derleme kontrolü yapıldı. Bu kontrolde Firebase arayüz taslakları kullanıldı. Yayın paketi veya fiziksel cihaz testi yapılmadı.
