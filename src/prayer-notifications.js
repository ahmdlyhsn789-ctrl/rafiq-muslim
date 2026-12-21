import { LocalNotifications } from '@capacitor/local-notifications';
import { Capacitor, registerPlugin } from '@capacitor/core';
import { PrayerTimes, Coordinates, CalculationMethod } from 'adhan';

const AdhanScheduler = registerPlugin('AdhanScheduler');

const prayers = [
  ['الفجر', 'fajr'],
  ['الظهر', 'dhuhr'],
  ['العصر', 'asr'],
  ['المغرب', 'maghrib'],
  ['العشاء', 'isha']
];

export async function schedulePrayerNotifications(lat, lon) {
  if (!Capacitor.isNativePlatform()) return;

  let permission = await LocalNotifications.checkPermissions();

  if (permission.display !== 'granted') {
    permission = await LocalNotifications.requestPermissions();
  }

  if (permission.display !== 'granted') {
    throw new Error('يجب السماح بإشعارات التطبيق');
  }

  const old = await LocalNotifications.getPending();
  const oldPrayerNotifications = old.notifications
    .filter(n => n.id >= 10000 && n.id < 11000)
    .map(n => ({ id: n.id }));

  if (oldPrayerNotifications.length) {
    await LocalNotifications.cancel({
      notifications: oldPrayerNotifications
    });
  }

  const coordinates = new Coordinates(lat, lon);
  const params = CalculationMethod.Egyptian();
  const notifications = [];
  const alarms = [];
  const now = new Date();

  for (let day = 0; day < 7; day++) {
    const date = new Date(
      now.getFullYear(),
      now.getMonth(),
      now.getDate() + day,
      12
    );

    const times = new PrayerTimes(coordinates, date, params);

    prayers.forEach(([name, key], index) => {
      const prayerDate = times[key];

      if (prayerDate > now) {
        notifications.push({
          id: 10000 + day * 10 + index,
          title: `حان الآن موعد صلاة ${name}`,
          body: 'حي على الصلاة.. رفيق المسلم',
          schedule: {
            at: prayerDate,
            allowWhileIdle: true
          }
        });

        alarms.push({
          at: prayerDate.getTime(),
          name
        });
      }
    });
  }

  const result = await LocalNotifications.schedule({
    notifications
  });

  await AdhanScheduler.scheduleAdhans({ alarms });

  return result.notifications.length;
}
