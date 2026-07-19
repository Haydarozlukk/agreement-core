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

## Bilinçli olarak kapsam dışında bırakılanlar

MVP; authentication, Kafka, Redis, mikroservisler, ödeme gateway'leri, webhook'lar, faiz, gecikme
cezası, döviz dönüşümü, erken kapama indirimi, iade, chargeback, muhasebe defteri, belge depolama,
bildirimler veya aktif sözleşme revizyonlarını içermez.

Bu özellikler, ilk sürümün sözleşme ve ödeme domain'inin doğruluğunu kanıtlamaya odaklanabilmesi için
ertelenmiştir. Bunların kapsam dışında olması üretimde önemsiz oldukları anlamına gelmez; bilinçli bir
mimari sıralama kararıdır.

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
└── shared
    └── domain
```

Bağımlılık yönü `API -> Application -> Domain` şeklindedir. Infrastructure katmanı, application/domain
tarafından sahip olunan port'ları uygular. Domain modelinde Spring veya persistence annotation'ı bulunmaz.

## Teknolojiler

- Java 21
- Spring Boot 4.1
- Maven
- Spring Web, Bean Validation ve RFC 9457 Problem Details
- Spring Data JPA, PostgreSQL ve Flyway
- JUnit 5, AssertJ, H2 ve PostgreSQL Testcontainers
- Docker Compose ve GitHub Actions

## Yerelde çalıştırma

Gereksinimler: JDK 21+ ve yerel PostgreSQL container'ı için Docker. Maven Wrapper projeye dahildir.

```bash
docker compose up -d
./mvnw test
./mvnw spring-boot:run
```

Windows PowerShell'de `./mvnw.cmd` kullanın.

Uygulama varsayılan olarak `jdbc:postgresql://localhost:5432/agreement_core` adresini ve kullanıcı adı
ile parola için `agreement_core` değerini kullanır. Farklı bir ortam için `DB_URL`, `DB_USERNAME` ve
`DB_PASSWORD` değişkenlerini tanımlayın. Hibernate şemayı doğrular; şemayı oluşturma veya değiştirme
yetkisi yalnızca Flyway'e aittir.

## API akışı

| Metot | Endpoint | Amaç |
|---|---|---|
| `POST` | `/api/customers` | Müşteri oluşturur |
| `GET` | `/api/customers/{id}` | Müşteriyi getirir |
| `POST` | `/api/agreements` | Taslak sözleşme oluşturur |
| `POST` | `/api/agreements/{id}/installment-schedule` | Aylık taksit planını bir kez üretir |
| `POST` | `/api/agreements/{id}/activate` | Geçerli taslağı aktifleştirir |
| `POST` | `/api/agreements/{id}/cancel` | Taslağı gerekçesiyle iptal eder |
| `GET` | `/api/agreements/{id}` | Bakiye, yaşam döngüsü, gecikme ve taksitleri getirir |
| `GET` | `/api/customers/{id}/agreements` | Müşterinin sözleşmelerini listeler |
| `POST` | `/api/agreements/{id}/payments` | Ödemeyi kaydeder ve dağıtır |
| `GET` | `/api/agreements/{id}/payments` | Değiştirilemez ödeme geçmişini sayfalar |

Çalıştırılabilir istek akışı [`docs/api-examples.http`](docs/api-examples.http) dosyasındadır. İş kuralı
hataları sabit bir `errorCode` içeren `application/problem+json` gövdesi kullanır. Optimistic locking ve
unique kayıt çakışmaları HTTP 409; biçimsel olarak geçerli olup domain kuralını ihlal eden komutlar HTTP
422 döndürür.

## Test stratejisi

- Saf domain testleri; yuvarlama, ay sonu tarihleri, yaşam döngüsü kuralları, kısmi/tam dağıtım, fazla
  ödeme, türetilmiş gecikme, para birimi güvenliği ve gelecek tarihli ödeme senaryolarını kapsar.
- Transactional application testi, müşteri oluşturmadan kalıcı kısmi ödemeye kadar aynı Flyway migration
  ve repository adapter'larıyla bütün akışı yürütür.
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

## Yol haritası

1. **Tamamlanan MVP:** domain çekirdeği, application use-case'leri, PostgreSQL/Flyway persistence,
   REST API, Problem Details, Docker Compose, CI, çalıştırılabilir API örnekleri ve katmanlı testler
2. **Sıradaki:** OpenAPI arayüzü, coverage raporlaması, gelişmiş sorgu sayfalama ve operasyonel health metrikleri
3. **İleri aşamalar:** güvenlik ve audit actor'ları, ters finansal hareketler, revizyonlar, provider
   entegrasyonu, outbox tabanlı event'ler ve bildirimler
