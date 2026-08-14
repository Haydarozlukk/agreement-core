# Agreement Core

[English](README.md) | **Türkçe**

Agreement Core; taksitli sözleşmeleri, ödeme dağıtımını, kalan borçları ve sözleşme yaşam döngüsü
geçişlerini açık finansal tutarlılık kurallarıyla yöneten domain odaklı bir backend projesidir.

Bu proje bilinçli olarak genel amaçlı bir CRUD örneği değildir. Temel amacı modüler bir Spring Boot
uygulamasında domain modelleme, deterministik finansal hesaplama, transaction sınırları, idempotency,
eşzamanlılık yönetimi ve test edilebilir iş kurallarını göstermektir.

## Bu proje neden var?

Taksitli sözleşmeler; kısmi ödemeler, yuvarlama, gecikmiş borçlar, yinelenen istekler ve eşzamanlı
güncellemeler devreye girene kadar basit görünür. Agreement Core bu kuralları açık hale getirir ve
framework bağımsız bir domain modelinde tutar.

## MVP kapsamı

İlk sürüm aşağıdaki yetenekleri destekler:

- Müşteri oluşturma
- Taslak sözleşme oluşturma
- Aylık taksit planı üretme
- Geçerli bir sözleşmeyi aktifleştirme
- Taslak sözleşmeyi iptal etme
- Kısmi veya tam ödeme kaydetme
- Ödemeleri en eski açık taksitten başlayarak dağıtma
- Kalan borcu ve güncel gecikme durumunu hesaplama
- Taksitleri ve değiştirilemez ödeme dağıtımlarını görüntüleme

Her endpoint bir personel JWT'si gerektirir (bkz. [Kimlik doğrulama](#kimlik-doğrulama)); müşteriye
yönelik bir giriş yoktur. [`frontend/`](frontend) dizinindeki React tabanlı yönetim paneli aynı API'yi
kullanır.

## Bilinçli olarak kapsam dışında bırakılanlar

MVP; Kafka, Redis, mikroservisler, döviz dönüşümü, erken kapama indirimi, iade, chargeback, belge
depolama, bildirimler veya aktif sözleşme revizyonlarını içermez. Tahsil edilebilir (bilgilendirme
amaçlı değil) bir gecikme cezası da ertelenmiştir — bkz.
[ADR 0008](docs/adr/0008-late-payment-penalty.md).

Bu özellikler, sürümün sözleşme ve ödeme domain'inin doğruluğunu kanıtlamaya odaklanmaya devam
edebilmesi için daha fazla kapsam almadan önce ertelenmiştir. Bunların kapsam dışında olması üretimde
önemsiz oldukları anlamına gelmez; bilinçli bir mimari sıralama kararıdır.

## Temel iş kuralları

- Sözleşme tutarı ve taksit sayısı pozitif olmalıdır.
- MVP, iki ondalık basamak kullanan TRY, USD ve EUR para birimlerini destekler.
- Bir sözleşme ve ona ait bütün ödemeler aynı para birimini kullanır.
- Taksit planı aylıktır ve açıkça verilen ilk vade tarihinde başlar.
- Bir taslak sözleşme için taksit planı yalnızca bir kez üretilebilir.
- Taksit tutarlarının toplamı sözleşme toplamına her zaman tam olarak eşittir.
- İlk taksitler aşağı yuvarlanır; kesin kalan tutar son taksite verilir.
- Taslak, kapanmış veya iptal edilmiş sözleşme ödeme kabul edemez.
- Ödemeler açık taksitlere önce vade tarihi, sonra sıra numarası dikkate alınarak dağıtılır.
- Kısmi ödeme desteklenir; fazla ödeme reddedilir.
- Bir dış ödeme referansı yalnızca bir kez kaydedilebilir.
- Gelecek tarihli ödeme reddedilir.
- Sözleşmenin kapanması ve ödeme dağıtımlarının kaydedilmesi tek veritabanı transaction'ında gerçekleşir.
- Bir ödeme en fazla bir kez ters kaydedilebilir; ters kayıt, etkilediği taksit bakiyelerini geri
  yükler ve sözleşme bu ödemeyle kapanmışsa yeniden açar. Orijinal ödeme kaydı asla değiştirilmez.
- Tahakkuk eden ceza, sorgu anında gecikmiş taksitlerden türetilir; `remainingBalance` veya kayıtlı
  herhangi bir tutarı etkilemez.

## Durum modeli

Yaşam döngüsü ve gecikme durumu bilinçli olarak ayrı kavramlardır.

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> ACTIVE: aktifleştir
    DRAFT --> CANCELLED: iptal et
    ACTIVE --> CLOSED: kalan borç sıfır olur
    CLOSED --> [*]
    CANCELLED --> [*]
```

Kalıcı yaşam döngüsü durumları `DRAFT`, `ACTIVE`, `CLOSED` ve `CANCELLED` değerleridir. `OVERDUE`
veritabanında saklanmaz; açık taksitlerden sorgu tarihinde türetilen güncel bir görünümdür. Aktif bir
sözleşme, en az bir taksitin `dueDate < asOfDate` olması ve pozitif kalan tutar taşıması halinde gecikmiştir.

## Aggregate sınırları

```mermaid
flowchart LR
    C["Customer aggregate"]
    A["Agreement aggregate<br/>Agreement + Installments"]
    P["Payment aggregate<br/>Payment + PaymentAllocations"]
    C -- CustomerId --> A
    A -- AgreementId --> P
    P -- InstallmentId --> A
```

- `Agreement`, sınırlı büyüklükteki taksit planına sahip olur ve finansal invariant'ları korur.
- `Payment`, değiştirilemez dağıtım geçmişine sahip olur ve Agreement nesne grafiğini büyütmez.
- Aggregate sınırları arasındaki referanslar yalnızca kimlik değerleriyle kurulur.
- Ödeme use-case'i Agreement'ı günceller ve Payment'ı aynı PostgreSQL transaction'ında atomik olarak ekler.

## Finansal örnek

```text
Sözleşme toplamı: 1.000,00 TRY

Taksitler:
1. 333,33 TRY
2. 333,33 TRY
3. 333,34 TRY

Ödeme: 500,00 TRY

Sonuç:
1. PAID             333,33 TRY
2. PARTIALLY_PAID   166,67 TRY
3. PENDING            0,00 TRY

Kalan borç: 500,00 TRY
```

## Mimari

Proje tek modüllü bir modüler monolit olarak başlar:

```text
com.agreementcore
├── agreement
│   ├── domain
│   ├── application
│   ├── infrastructure
│   └── api
├── customer
│   └── domain
├── payment
│   ├── domain
│   ├── application
│   ├── infrastructure
│   └── api
├── user
│   ├── domain
│   ├── application
│   ├── infrastructure
│   └── api
├── ledger
│   ├── domain
│   ├── application
│   └── infrastructure
└── shared
    ├── domain
    ├── application
    └── infrastructure
```

Bağımlılık yönü `API -> Application -> Domain` şeklindedir. Infrastructure katmanı, application/domain
tarafından sahip olunan port'ları uygular. Domain modelinde Spring veya persistence annotation'ı bulunmaz.

## Teknolojiler

- Java 21
- Spring Boot 4.1, Spring Security (stateless JWT)
- Maven
- Spring Web, Bean Validation ve RFC 9457 Problem Details
- Spring Data JPA, PostgreSQL ve Flyway
- springdoc-openapi (Swagger UI, kimlik doğrulamalı)
- stripe-java (sandbox modunda Checkout + webhook entegrasyonu)
- JUnit 5, AssertJ, MockMvc, H2 ve PostgreSQL Testcontainers
- React + Vite + TypeScript yönetim paneli ([`frontend/`](frontend))
- Docker Compose, Docker (üretim image'ları + Caddy reverse proxy) ve GitHub Actions (CI + CD)

## Kimlik doğrulama

`/api/auth/login` ve `/actuator/health` dışındaki her `/api/**` endpoint'i, `POST /api/auth/login`
ile alınan bir bearer JWT gerektirir. İki personel rolü vardır: `ADMIN` (`/api/users` üzerinden
personel hesaplarını da yönetir) ve `OPERATOR` (günlük müşteri/sözleşme/ödeme işlemleri). Hiç hesap
yokken uygulama ilk `ADMIN` hesabını `ADMIN_BOOTSTRAP_USERNAME`/`ADMIN_BOOTSTRAP_PASSWORD` ortam
değişkenlerinden oluşturur. Giriş denemeleri kullanıcı adı+IP bazında hız sınırlamasına tabidir ve her
değiştirici istek bir `audit_log` tablosuna kaydedilir. Gerekçe için bkz.
[ADR 0007](docs/adr/0007-authentication-and-authorization.md).

## Finansal derinlik

Bir sözleşmeyi aktifleştirmek, bir ödeme kaydetmek ve bir ödemeyi ters kaydetmek her seferinde
dengeli bir çift kayıtlı muhasebe grubu (`RECEIVABLE`/`CASH`/`REVENUE`) append-only bir ledger'a
yazar — bkz. `GET /api/agreements/{id}/ledger`. Bir ters kayıt (`POST .../payments/{paymentId}/reversals`)
ilgili ödemenin dağıttığı tutarı birebir geri alır ve sözleşme artık tam ödenmemişse
`CLOSED` durumundaki sözleşmeyi yeniden açar; orijinal ödemenin kendisi değiştirilemez kalır.
Bir sözleşmenin `accruedPenalty` alanı türetilmiş, bilgilendirme amaçlı sabit günlük oranlı bir
gecikme cezasıdır (henüz tahsil edilebilir değil — bkz.
[ADR 0008](docs/adr/0008-late-payment-penalty.md)).

Sandbox modunda bir Stripe Checkout entegrasyonu, istemciye güvenmek yerine ödemenin gerçek
(test modunda) bir ödeme sayfası üzerinden alınmasını sağlar: checkout-session endpoint'i tutarı
doğrular, Stripe ödeme sayfasını barındırır ve `POST /api/webhooks/stripe` (JWT değil, imza ile
doğrulanır) Stripe ödemeyi onayladığında kaydı yapar. Bkz. [`docs/stripe-sandbox.md`](docs/stripe-sandbox.md)
— çalıştırmak için kendi Stripe test anahtarınız gerekir.

## Yerelde çalıştırma

Gereksinimler: JDK 21+, Node 20+ ve yerel PostgreSQL container'ı için Docker. Maven Wrapper projeye
dahildir.

```bash
docker compose up -d
JWT_SECRET=$(openssl rand -base64 48) \
ADMIN_BOOTSTRAP_USERNAME=admin \
ADMIN_BOOTSTRAP_PASSWORD=change-this-dev-password \
  ./mvnw spring-boot:run
```

İkinci bir terminalde:

```bash
cd frontend
npm install
npm run dev
```

Frontend geliştirme sunucusu `/api/**` isteklerini `http://localhost:8080` adresine proxy'ler; Vite'ın
bastığı adresi (genellikle `http://localhost:5173`) açıp yukarıdaki bootstrap admin bilgileriyle giriş
yapabilirsiniz.

Windows PowerShell'de `./mvnw.cmd` kullanın; ortam değişkenlerini `NAME=value` ön ekiyle değil
`$env:NAME = "value"` ile tanımlayın.

Backend varsayılan olarak `jdbc:postgresql://localhost:5432/agreement_core` adresini ve kullanıcı adı
ile parola için `agreement_core` değerini kullanır. Farklı bir ortam için `DB_URL`, `DB_USERNAME` ve
`DB_PASSWORD` değişkenlerini tanımlayın. Hibernate şemayı doğrular; şemayı oluşturma veya değiştirme
yetkisi yalnızca Flyway'e aittir. Testler için ekstra ortam değişkeni gerekmez — test profili
kendi değerlerini sağlar; `./mvnw test` yeterlidir.

## Canlıya alma

[`docs/deployment.md`](docs/deployment.md), backend, frontend ve Postgres'i `docker-compose.prod.yml`
ile bir sunucuda birlikte çalıştırmak için bir runbook'tur; gerçek bir alan adı için otomatik HTTPS'i
Caddy sağlar. `.github/workflows/cd.yml`, `main`'e her push'ta her iki image'ı da GHCR'ye yayınlar.

## API akışı

| Metot | Endpoint | Amaç |
|---|---|---|
| `POST` | `/api/auth/login` | Kimlik doğrular ve JWT döndürür |
| `POST` | `/api/users` | Personel hesabı oluşturur (yalnızca ADMIN) |
| `GET` | `/api/users` | Personel hesaplarını listeler (yalnızca ADMIN) |
| `POST` | `/api/customers` | Müşteri oluşturur |
| `GET` | `/api/customers/{id}` | Müşteriyi getirir |
| `GET` | `/api/customers` | Müşterilerde arama/listeleme yapar (sayfalı) |
| `POST` | `/api/agreements` | Taslak sözleşme oluşturur |
| `POST` | `/api/agreements/{id}/installment-schedule` | Aylık taksit planını bir kez üretir |
| `POST` | `/api/agreements/{id}/activate` | Geçerli taslağı aktifleştirir |
| `POST` | `/api/agreements/{id}/cancel` | Taslağı gerekçesiyle iptal eder |
| `GET` | `/api/agreements/{id}` | Bakiye, yaşam döngüsü, gecikme ve taksitleri getirir |
| `GET` | `/api/agreements` | Sözleşmeleri listeler (sayfalı) |
| `GET` | `/api/customers/{id}/agreements` | Müşterinin sözleşmelerini listeler |
| `POST` | `/api/agreements/{id}/payments` | Ödemeyi kaydeder ve dağıtır |
| `GET` | `/api/agreements/{id}/payments` | Değiştirilemez ödeme geçmişini sayfalar |
| `POST` | `/api/agreements/{id}/payments/{paymentId}/reversals` | Bir ödemeyi ters kaydeder (örn. karşılıksız çek) |
| `GET` | `/api/agreements/{id}/ledger` | Çift kayıtlı ledger'ı sayfalar |
| `POST` | `/api/agreements/{id}/payments/checkout-sessions` | Stripe Checkout oturumu oluşturur (sandbox) |
| `POST` | `/api/webhooks/stripe` | Stripe'ın tamamlanan checkout'u onaylamak için çağırdığı endpoint |

Çalıştırılabilir istek akışı [`docs/api-examples.http`](docs/api-examples.http) dosyasındadır. İş kuralı
hataları sabit bir `errorCode` içeren `application/problem+json` gövdesi kullanır. Optimistic locking ve
unique kayıt çakışmaları HTTP 409; biçimsel olarak geçerli olup domain kuralını ihlal eden komutlar HTTP
422; eksik/geçersiz token 401, rol ihlalleri ise aynı problem+json biçiminde 403 döndürür. Swagger UI
`/swagger-ui.html` adresinde (kimlik doğrulamalı) sunulur.

## Test stratejisi

- Saf domain testleri; yuvarlama, ay sonu tarihleri, yaşam döngüsü kuralları, kısmi/tam dağıtım, fazla
  ödeme, türetilmiş gecikme, para birimi güvenliği ve gelecek tarihli ödeme senaryolarını kapsar.
- Transactional application testi, müşteri oluşturmadan kalıcı kısmi ödemeye kadar aynı Flyway migration
  ve repository adapter'larıyla (yeni listeleme endpoint'leri dahil) bütün akışı yürütür.
- `MockMvc` tabanlı bir güvenlik testi gerçek filter chain'i sürer: kimliksiz istek reddi, geçersiz
  kimlik bilgileri, uçtan uca giriş-sonra-kimlikli-istek akışı, rol zorlaması (`ADMIN` / `OPERATOR`)
  ve giriş hız sınırlaması.
- Birim testleri JWT üretme/ayrıştırma/kurcalama, giriş hız sınırlayıcısının kilitleme penceresi, ödeme
  ters kaydı (kapanmış bir sözleşmeyi yeniden açma dahil) ve gecikme cezası hesaplamasını kapsar.
- Bir workflow entegrasyon testi tam bir aktifleştir → öde → ters kayıt döngüsü çalıştırıp ortaya çıkan
  ledger'ın dengeli olduğunu (borç = alacak) doğrular.
- Bir Stripe webhook testi, `stripe-java`'nın kendi test-imzalama yardımcısını kullanarak imza
  kabul/red mantığını doğrular — bu kısım için gerçek bir Stripe hesabı gerekmez (gerçek hesap
  gerektiren kısımlar için bkz. [`docs/stripe-sandbox.md`](docs/stripe-sandbox.md)).
- PostgreSQL Testcontainers testi migration'ı gerçek veritabanı motorunda doğrular. Docker olmayan
  makinelerde otomatik atlanır ve GitHub Actions üzerinde çalışır.
- H2 yalnızca hızlı yerel geri bildirim için test profilinde bulunur; üretim yapılandırması PostgreSQL'i hedefler.

## Mimari kararlar

Modelin arkasındaki kararlar [`docs/adr`](docs/adr) dizininde kayıtlıdır:

- Kalıcı `OVERDUE` yaşam döngüsü durumu yerine türetilmiş gecikme
- Ayrı Agreement ve Payment aggregate'ları
- Parasal kesinlik ve taksit planı yuvarlaması
- Idempotency ve eşzamanlılık stratejisi
- Bilinçli MVP kapsam kararları
- Aylık vade tarihi politikası
- İki personel rollü stateless JWT kimlik doğrulaması
- Türetilmiş, bilgilendirme amaçlı gecikme cezası

## Yol haritası

1. **Tamamlanan MVP:** domain çekirdeği, application use-case'leri, PostgreSQL/Flyway persistence,
   REST API, Problem Details, Docker Compose, CI, çalıştırılabilir API örnekleri ve katmanlı testler
2. **Tamamlandı:** JWT kimlik doğrulama ve RBAC, audit log, giriş hız sınırlaması, OpenAPI/Swagger UI,
   sayfalı müşteri/sözleşme listeleme, React tabanlı yönetim paneli ve üretim Docker/Compose/CD
   deployment dosyaları
3. **Tamamlandı:** çift kayıtlı ledger, ödeme ters kaydı, türetilmiş gecikme cezası ve sandbox modunda
   Stripe Checkout + webhook entegrasyonu
4. **Sıradaki:** coverage raporlaması, gelişmiş sorgu filtreleri, token iptal/blocklist mekanizması,
   `/actuator/health` ötesinde operasyonel metrikler ve cezayı tahsil edilebilir hale getirme
5. **İleri aşamalar:** sözleşme revizyonları, outbox tabanlı event'ler ve bildirimler
