import { useCallback, useEffect, useState } from 'react';
import {
  bookingApi, createId, eventApi, facultyApi, insightsApi, moduleApi,
  readCollection, studentApi, writeCollection,
} from './api';
import { initialNotifications, moduleConfig, seedData } from './data';

const emptyData = () => Object.fromEntries(Object.keys(seedData).map((key) => [key, []]));

function localData() {
  return Object.fromEntries(Object.entries(seedData).map(([key, value]) => [key, readCollection(key, value)]));
}

function recordPayload(key, record) {
  return Object.fromEntries(moduleConfig[key].fields.map(([field]) => [field, record[field] ?? '']));
}

function resourceLabel(resource) {
  return `${resource.name} · ${resource.location}`;
}

function localBookableResources(data) {
  return [
    ...data.classrooms.map((item) => ({
      id: item.id, resourceType: item.type === 'Seminar room' ? 'SEMINAR_HALL' : 'CLASSROOM',
      name: item.name, location: item.building, status: item.status === 'Available' ? 'AVAILABLE' : 'IN_USE',
      quantity: 1,
    })),
    ...data.laboratories.map((item) => ({
      id: item.id, resourceType: 'LABORATORY', name: item.name, location: item.building,
      status: item.status === 'Available' ? 'AVAILABLE' : 'IN_USE', quantity: 1,
    })),
    ...data.equipment.map((item) => ({
      id: item.id, resourceType: 'EQUIPMENT', name: item.name, location: item.location,
      status: item.status === 'Available' ? 'AVAILABLE' : 'IN_USE', quantity: Number(item.quantity),
    })),
  ];
}

function timeText(value) {
  return String(value || '').slice(0, 5);
}

function mapBooking(record, resources, user) {
  const resource = resources.find((item) => Number(item.id) === Number(record.resourceId)
    && item.resourceType === record.resourceType);
  const status = String(record.status || '').toUpperCase();
  return {
    id: String(record.id),
    resource: resource ? resourceLabel(resource) : record.resourceName || 'Campus resource',
    resourceId: Number(record.resourceId),
    resourceType: record.resourceType,
    date: String(record.bookingDate),
    time: `${timeText(record.startTime)} - ${timeText(record.endTime)}`,
    requestedBy: record.requesterName || (record.userId === user?.id ? user.fullName : record.userId),
    purpose: record.purpose,
    status: status === 'REJECTED' || status === 'DECLINED' ? 'Declined'
      : status === 'CANCELLED' ? 'Cancelled'
        : status.charAt(0) + status.slice(1).toLowerCase(),
  };
}

function bookingPayload(record, resources) {
  const resource = resources.find((item) => resourceLabel(item) === record.resource);
  if (!resource) throw new Error('The selected resource is no longer available. Refresh and choose another resource.');
  const match = String(record.time || '').match(/^(\d{1,2}):(\d{2})\s*[–-]\s*(\d{1,2}):(\d{2})$/);
  if (!match) throw new Error('Enter a valid booking time range, such as 10:00 - 12:00.');
  const [, startHour, startMinute, endHour, endMinute] = match;
  return {
    resourceId: Number(record.resourceId || resource.id),
    resourceType: record.resourceType || resource.resourceType,
    bookingDate: record.date,
    startTime: `${startHour.padStart(2, '0')}:${startMinute}`,
    endTime: `${endHour.padStart(2, '0')}:${endMinute}`,
    purpose: record.purpose,
  };
}

function apiFor(key) {
  if (key === 'students') return studentApi;
  if (key === 'faculty') return facultyApi;
  if (key === 'events') return eventApi;
  return moduleApi;
}

function createRecord(key, api, record) {
  return key === 'students' || key === 'faculty'
    ? api.create(record)
    : api.create(key, record);
}

function updateRecord(key, api, id, record) {
  return key === 'students' || key === 'faculty'
    ? api.update(id, record)
    : api.update(key, id, record);
}

function deleteRecord(key, api, id) {
  return key === 'students' || key === 'faculty'
    ? api.remove(id)
    : api.remove(key, id);
}

function difference(previous, next) {
  const added = next.filter((item) => !previous.some((row) => String(row.id) === String(item.id)));
  const removed = previous.filter((item) => !next.some((row) => String(row.id) === String(item.id)));
  const changed = next.filter((item) => {
    const old = previous.find((row) => String(row.id) === String(item.id));
    return old && JSON.stringify(old) !== JSON.stringify(item);
  });
  return { added, removed, changed };
}

export default function useCampusData(apiMode, user) {
  const [data, setData] = useState(() => apiMode ? emptyData() : localData());
  const [notifications, setNotifications] = useState(() => apiMode ? [] : readCollection('notifications', initialNotifications));
  const [registeredEvents, setRegisteredEvents] = useState(() => apiMode ? [] : readCollection('event-registrations', []));
  const [resources, setResources] = useState(() => apiMode ? [] : localBookableResources(localData()));
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [savingCount, setSavingCount] = useState(0);
  const [error, setError] = useState('');
  const busy = savingCount > 0;

  const refreshDashboard = useCallback(async () => {
    if (!apiMode) return;
    try {
      setDashboard(await insightsApi.dashboard());
      setError('');
    } catch (requestError) {
      setError(`Campus data was saved, but dashboard statistics could not be refreshed: ${requestError.message}`);
    }
  }, [apiMode]);

  const load = useCallback(async () => {
    if (!apiMode) {
      setData(localData());
      setNotifications(readCollection('notifications', initialNotifications));
      setResources(localBookableResources(localData()));
      setLoading(false);
      setError('');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const [
        students, faculty, courses, classrooms, laboratories, equipment, events, bookings,
        bookableResources, notificationRecords, dashboardStats,
      ] = await Promise.all([
        studentApi.list(),
        facultyApi.list(),
        moduleApi.list('courses'),
        moduleApi.list('classrooms'),
        moduleApi.list('laboratories'),
        moduleApi.list('equipment'),
        eventApi.list('events'),
        bookingApi.list(),
        bookingApi.resources(),
        moduleApi.list('notifications'),
        insightsApi.dashboard(),
      ]);
      const nextResources = bookableResources.map((item) => ({ ...item, id: Number(item.id) }));
      setResources(nextResources);
      setData({
        students, faculty, courses, classrooms, laboratories, equipment, events,
        bookings: bookings.map((item) => mapBooking(item, nextResources, user)),
      });
      setNotifications(notificationRecords);
      setDashboard(dashboardStats);
      setRegisteredEvents([]);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }, [apiMode, user]);

  useEffect(() => {
    if (apiMode) {
      setData(emptyData());
      setNotifications([]);
      setRegisteredEvents([]);
      setResources([]);
      setDashboard(null);
    }
    void load();
  }, [load]);

  const searchRecords = useCallback(async (key, term) => {
    if (!apiMode) return data[key];
    if (key === 'students') return studentApi.search(term);
    if (key === 'faculty') {
      const all = await facultyApi.list();
      const needle = term.toLowerCase();
      return all.filter((item) => [item.name, item.email, item.department]
        .some((value) => String(value || '').toLowerCase().includes(needle)));
    }
    return moduleApi.list(key, term);
  }, [apiMode, data]);

  const saveModule = useCallback(async (key, next) => {
    if (!apiMode) {
      writeCollection(key, next);
      setData((current) => ({ ...current, [key]: next }));
      if (['classrooms', 'laboratories', 'equipment'].includes(key)) {
        setResources(localBookableResources({ ...data, [key]: next }));
      }
      return true;
    }
    setSavingCount((count) => count + 1);
    try {
      const previous = data[key] || [];
      const { added, removed, changed } = difference(previous, next);
      if (key === 'bookings') {
        if (added.length) {
          const created = await bookingApi.create(bookingPayload(added[0], resources));
          const saved = mapBooking(created, resources, user);
          setData((current) => ({ ...current, bookings: [saved, ...current.bookings] }));
        } else if (removed.length) {
          const removedItem = removed[0];
          if (removedItem.status === 'Pending') {
            await bookingApi.remove(removedItem.id);
            setData((current) => ({ ...current, bookings: current.bookings.filter((item) => item.id !== removedItem.id) }));
          } else {
            const cancelled = await bookingApi.cancel(removedItem.id);
            const saved = mapBooking(cancelled, resources, user);
            setData((current) => ({ ...current, bookings: current.bookings.map((item) => item.id === saved.id ? saved : item) }));
          }
        } else if (changed.length) {
          const item = changed[0];
          const old = previous.find((row) => String(row.id) === String(item.id));
          let updated;
          if (old.status === 'Pending' && item.status === 'Approved') {
            updated = await bookingApi.approve(item.id);
          } else if (old.status === 'Pending' && item.status === 'Declined') {
            updated = await bookingApi.reject(item.id);
          } else {
            updated = await bookingApi.update(item.id, bookingPayload(item, resources));
          }
          const saved = mapBooking(updated, resources, user);
          setData((current) => ({ ...current, bookings: current.bookings.map((row) => row.id === saved.id ? saved : row) }));
        }
      } else {
        const api = apiFor(key);
        const persisted = new Map();
        for (const item of added) {
          persisted.set(String(item.id), await createRecord(key, api, recordPayload(key, item)));
        }
        for (const item of changed) {
          const saved = await updateRecord(key, api, item.id, recordPayload(key, item));
          persisted.set(String(item.id), saved);
        }
        for (const item of removed) {
          await deleteRecord(key, api, item.id);
        }
        const nextRecords = next.filter((item) => !removed.some((row) => String(row.id) === String(item.id)))
          .map((item) => persisted.get(String(item.id)) || item);
        setData((current) => ({ ...current, [key]: nextRecords }));
        if (['classrooms', 'laboratories', 'equipment'].includes(key)) {
          const updatedResources = await bookingApi.resources();
          setResources(updatedResources.map((item) => ({ ...item, id: Number(item.id) })));
        }
      }
      await refreshDashboard();
      return true;
    } finally {
      setSavingCount((count) => Math.max(0, count - 1));
    }
  }, [apiMode, data, refreshDashboard, resources, user]);

  const saveNotifications = useCallback(async (next) => {
    if (!apiMode) {
      writeCollection('notifications', next);
      setNotifications(next);
      return true;
    }
    setSavingCount((count) => count + 1);
    try {
      const { added, removed, changed } = difference(notifications, next);
      const persisted = new Map();
      for (const item of added) {
        persisted.set(String(item.id), await moduleApi.create('notifications', {
          title: item.title, detail: item.detail, time: item.time, type: item.type, read: item.read,
        }));
      }
      for (const item of changed) {
        persisted.set(String(item.id), await moduleApi.update('notifications', item.id, {
          title: item.title, detail: item.detail, time: item.time, type: item.type, read: item.read,
        }));
      }
      for (const item of removed) await moduleApi.remove('notifications', item.id);
      setNotifications(next.filter((item) => !removed.some((row) => String(row.id) === String(item.id)))
        .map((item) => persisted.get(String(item.id)) || item));
      await refreshDashboard();
      return true;
    } finally {
      setSavingCount((count) => Math.max(0, count - 1));
    }
  }, [apiMode, notifications, refreshDashboard]);

  const registerEvent = useCallback(async (eventId) => {
    if (!apiMode) {
      const updatedEvents = data.events.map((event) => String(event.id) === String(eventId)
        ? { ...event, attendees: Number(event.attendees) + 1 } : event);
      const updatedRegistrations = [...registeredEvents, eventId];
      writeCollection('events', updatedEvents);
      writeCollection('event-registrations', updatedRegistrations);
      setData((current) => ({ ...current, events: updatedEvents }));
      setRegisteredEvents(updatedRegistrations);
      return;
    }
    setSavingCount((count) => count + 1);
    try {
      const event = await eventApi.register(eventId);
      setData((current) => ({
        ...current,
        events: current.events.map((item) => String(item.id) === String(event.id) ? event : item),
      }));
      setRegisteredEvents((current) => [...current, String(eventId)]);
      await refreshDashboard();
    } finally {
      setSavingCount((count) => Math.max(0, count - 1));
    }
  }, [apiMode, data.events, refreshDashboard, registeredEvents]);

  const addNotification = useCallback(async (title, detail, type) => {
    const record = {
      id: createId(), title, detail, type, time: new Date().toLocaleString(), read: false,
    };
    await saveNotifications([record, ...notifications]);
  }, [notifications, saveNotifications]);

  return {
    data, notifications, registeredEvents, resources, dashboard, loading, busy, error,
    reload: load, searchRecords, saveModule, saveNotifications, registerEvent, addNotification,
  };
}

export { resourceLabel };
