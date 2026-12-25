# Clinic Android randevu bağlantısı

- Android, mevcut danışan oturumu ile randevu formuna özel bir doğrulama anahtarı ister. Form ad soyad ve e-postayı hesap bilgileriyle doldurur. Hesapta kayıtlı bir fatura telefonu varsa boş telefon alanına eklenir. Diğer durumda danışan telefonu girer.
- WordPress bu anahtarı ilgili terapist ve geçerli danışan oturumu üzerinden doğrular. Randevuya uygulama hesabı kimliği ve kaynak bilgisi kaydedilir. Randevu merkezinde “Kayıtlı danışan · Uygulamadan” görünür. Terapistin mevcut danışan dosyasına bağlantı ayrı bir adımdır.
- Uygulama kaydı doğrulanamadığında mevcut form kullanılabilir. Hesap profili alınabiliyorsa ad ve e-posta doldurulur. Talep mevcut web akışından gider.
- Yama, kütüphanedeki Clinic beta.45 arşivindeki randevu dosyalarına göre hazırlanmıştır. Önce kurulu kaynakla `patch --dry-run -p1 < clinic-app-booking.patch` yapın. Kurulu kaynak farklıysa değişikliği ilgili sürüme taşıyın. Eski eklentinin tamamını yüklemeyin.
- Sunucuda Clinic hesap köprüsü (`ikc_account_session_user`, `ikc_account_is_client`) gerekir. Yama uygulandıktan sonra bir yönetici WordPress yönetimini açmalı ve randevu tablosuna `clinic_account_id`, `clinic_pass_hash` ve eşsiz indeksin eklendiği doğrulanmalıdır. Fiziksel cihazda girişli ve normal web randevusu ayrı ayrı denenmelidir.
