import './style.css';
import { PrayerTimes, Coordinates, CalculationMethod } from 'adhan';
import { Geolocation } from '@capacitor/geolocation';
import { schedulePrayerNotifications } from './prayer-notifications.js';

const names = [
  ['Fajr','الفجر'],
  ['Sunrise','الشروق'],
  ['Dhuhr','الظهر'],
  ['Asr','العصر'],
  ['Maghrib','المغرب'],
  ['Isha','العشاء']
];

document.querySelector('#app').innerHTML = `
<header>
  <div class="brand">☪ رفيق المسلم</div>
  <p>رفيقك اليومي للعبادة والطمأنينة</p>
</header>
<main>
  <section class="welcome">
    <span>السلام عليكم ورحمة الله وبركاته</span>
    <h1>أهلاً بك في رفيق المسلم</h1>
    <p>اجعل يومك عامرًا بذكر الله</p>
  </section>
  <section class="prayer">
    <h2>مواقيت الصلاة</h2>
    <p id="date">جاري تحميل التاريخ...</p>
    <p id="location">جاري تحديد موقعك...</p>
    <h3 id="next-prayer">جاري حساب الصلاة القادمة...</h3>
    <div id="prayers" class="prayer-grid"></div>
  </section>
  <section class="menu">
    <button data-page="القبلة">🧭 القبلة</button>
    <button data-page="الأذكار">📿 الأذكار</button>
    <button data-page="الأدعية">🤲 الأدعية</button>
    <button data-page="المصحف">📖 المصحف</button>
    <button data-page="التقويم الهجري">🌙 التقويم الهجري</button>
    <button data-page="السبحة">🔢 السبحة</button>
  </section>
  <p id="message" class="message"></p>
</main>
<footer>اللهم اجعل هذا العمل خالصًا لوجهك الكريم</footer>
`;

const formatTime = date => date.toLocaleTimeString('ar-EG',{
  hour:'2-digit',minute:'2-digit',hour12:true
});

async function loadPrayerTimes(){
  let lat = 28.1099;
  let lon = 30.7503;
  let place = 'المنيا - موقع احتياطي';

  try {
    const permission = await Geolocation.checkPermissions();
    if(permission.location === 'granted' || permission.coarseLocation === 'granted'){
      const pos = await Geolocation.getCurrentPosition({enableHighAccuracy:true,timeout:12000});
      lat = pos.coords.latitude;
      lon = pos.coords.longitude;
      place = 'موقعك الحالي';
    } else {
      const permissionResult = await Geolocation.requestPermissions();
      if(permissionResult.location === 'granted' || permissionResult.coarseLocation === 'granted'){
        const pos = await Geolocation.getCurrentPosition({enableHighAccuracy:true,timeout:12000});
        lat = pos.coords.latitude;
        lon = pos.coords.longitude;
        place = 'موقعك الحالي';
      }
    }
  } catch(error) {
    console.log('استخدام موقع المنيا الاحتياطي',error);
  }

  const coordinates = new Coordinates(lat,lon);
  const params = CalculationMethod.Egyptian();
  const now = new Date();
  const times = new PrayerTimes(coordinates,now,params);

  try {
    const count = await schedulePrayerNotifications(lat, lon);
    document.querySelector('#message').textContent =
      count ? `تم تجهيز ${count} تنبيهًا لمواعيد الصلاة القادمة بإذن الله` :
      'افتح التطبيق على هاتفك لتفعيل تنبيهات الصلاة.';
  } catch (error) {
    console.error('خطأ في جدولة الصلاة:', error);
    document.querySelector('#message').textContent =
      'لم يتم تفعيل التنبيهات. تأكد من السماح بالإشعارات.';
  }

  document.querySelector('#date').textContent =
    now.toLocaleDateString('ar-EG',{weekday:'long',year:'numeric',month:'long',day:'numeric'});
  document.querySelector('#location').textContent = '📍 '+place;

  document.querySelector('#prayers').innerHTML = names.map(([key,label])=>`
    <div><b>${label}</b><span>${formatTime(times[key.charAt(0).toLowerCase()+key.slice(1)])}</span></div>
  `).join('');

  const upcoming = [
    ['الفجر',times.fajr],
    ['الشروق',times.sunrise],
    ['الظهر',times.dhuhr],
    ['العصر',times.asr],
    ['المغرب',times.maghrib],
    ['العشاء',times.isha]
  ].find(item=>item[1]>now);

  document.querySelector('#next-prayer').textContent = upcoming
    ? `الصلاة القادمة: ${upcoming[0]} - ${formatTime(upcoming[1])}`
    : `صلاة الفجر القادمة: ${formatTime(new Date(times.fajr.getTime()+86400000))}`;
}

document.querySelectorAll('.menu button').forEach(button=>{
  button.addEventListener('click',()=>{
    document.querySelector('#message').textContent =
      `قسم ${button.dataset.page} هنضيفه في الخطوات القادمة بإذن الله.`;
  });
});

loadPrayerTimes();
