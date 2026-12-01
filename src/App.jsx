import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity, AlertCircle, ArrowRight, ArrowUpRight, Bell, BookOpen, Building2, CalendarCheck, CalendarDays,
  Camera, ChartNoAxesCombined, Check, CheckCheck, ChevronDown, ChevronLeft, ChevronRight,
  ClipboardList, Clock3, Download, Filter, FlaskConical, GraduationCap, LayoutDashboard,
  LockKeyhole, LogOut, Mail, Menu, Monitor, PanelsTopLeft, Pencil, Plus, Search, Settings,
  ShieldCheck, Sparkles, Trash2, UsersRound, Wrench, X,
} from 'lucide-react';
import {
  chartData, moduleConfig, navigation,
} from './data';
import {
  apiConfigured, authApi, clearApiAccessToken, createId, hasApiAccessToken, insightsApi,
  readCollection, writeCollection,
} from './api';
import useCampusData from './useCampusData';
import {
  Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';

const pageMeta = {
  '/': ['Good morning, Alex', 'Here’s what’s happening across your campus today.'],
  '/students': ['Student directory', 'A connected view of your campus community.'],
  '/faculty': ['Faculty directory', 'Manage the people shaping tomorrow.'],
  '/courses': ['Course catalog', 'Keep learning programs organized and accessible.'],
  '/classrooms': ['Classrooms', 'Make every learning space work better.'],
  '/laboratories': ['Laboratories', 'Manage specialist spaces and lab operations.'],
  '/equipment': ['Equipment inventory', 'Know what you have, where it is, and what needs attention.'],
  '/events': ['Campus events', 'Make more room for moments that bring your campus together.'],
  '/resource-booking': ['Book a resource', 'Find and reserve the right space for what’s next.'],
  '/booking-management': ['Booking management', 'Review requests and keep campus resources moving.'],
  '/notifications': ['Notifications', 'Stay in the loop with your campus activity.'],
  '/reports': ['Reports & insights', 'A clearer picture of how your campus is performing.'],
  '/settings': ['Settings', 'Make your campus workspace feel like yours.'],
};

const iconComponents = {
  Activity, AlertCircle, ArrowRight, ArrowUpRight, Bell, BookOpen, Building2, CalendarCheck, CalendarDays,
  Camera, ChartNoAxesCombined, Check, CheckCheck, ChevronDown, ChevronLeft, ChevronRight,
  ClipboardList, Clock3, Download, Filter, FlaskConical, GraduationCap, LayoutDashboard,
  LockKeyhole, LogOut, Mail, Menu, Monitor, PanelsTopLeft, Pencil, Plus, Search, Settings,
  ShieldCheck, Sparkles, Trash2, UsersRound, Wrench, X,
};

function Icon({ name, size = 18, ...props }) {
  const Component = iconComponents[name] || Activity;
  return <Component size={size} strokeWidth={1.8} {...props} />;
}

function App() {
  const [loggedIn, setLoggedIn] = useState(() => apiConfigured ? safeHasApiToken() : readAuthenticated());
  const [authLoading, setAuthLoading] = useState(() => apiConfigured && safeHasApiToken());
  const [authError, setAuthError] = useState('');
  const [user, setUser] = useState(() => apiConfigured ? null : { id: 'local-user', fullName: 'Alex Morgan' });
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [globalSearch, setGlobalSearch] = useState('');
  const [toast, setToast] = useState('');
  const toastTimer = useRef(null);
  const location = useLocation();
  const navigate = useNavigate();
  const campus = useCampusData(apiConfigured && loggedIn && !authLoading, user);
  const unreadCount = campus.notifications.filter((item) => !item.read).length;
  const currentLabel = navigation.flatMap((group) => group.items).find((item) => item.path === location.pathname)?.label
    || ({ '/reports': 'Reports', '/settings': 'Settings' }[location.pathname] || 'Dashboard');

  const notify = useCallback((message, type = 'success') => {
    window.clearTimeout(toastTimer.current);
    setToast({ message, type });
    toastTimer.current = window.setTimeout(() => setToast(null), 3200);
  }, []);

  useEffect(() => {
    if (!apiConfigured || !safeHasApiToken()) {
      setAuthLoading(false);
      return undefined;
    }
    let active = true;
    authApi.currentUser().then((currentUser) => {
      if (!active) return;
      setUser(currentUser);
      setLoggedIn(true);
      setAuthError('');
    }).catch((error) => {
      if (!active) return;
      setAuthError(error.message);
      setLoggedIn(false);
      try {
        clearApiAccessToken();
      } catch (storageError) {
        setAuthError(`${error.message} ${storageError.message}`);
      }
    }).finally(() => {
      if (active) setAuthLoading(false);
    });
    return () => { active = false; };
  }, []);

  const saveModule = async (key, next, message) => {
    try {
      await campus.saveModule(key, next);
      if (message) notify(message);
      return true;
    } catch (error) {
      notify(error.message, 'error');
      return false;
    }
  };
  const saveNotifications = async (next) => {
    try {
      return await campus.saveNotifications(next);
    } catch (error) {
      notify(error.message, 'error');
      return false;
    }
  };
  const addNotification = async (title, detail, type) => {
    try {
      await campus.addNotification(title, detail, type);
    } catch (error) {
      notify(`The campus update was saved, but its notification could not be created: ${error.message}`, 'error');
    }
  };
  const login = async (email, password, remember) => {
    if (apiConfigured) {
      const response = await authApi.login({ email, password }, remember);
      setUser(response.user);
      setLoggedIn(true);
      setAuthError('');
      navigate('/');
      return true;
    }
    try {
      if (remember) {
        localStorage.setItem('smart-campus-auth', 'true');
        sessionStorage.removeItem('smart-campus-session');
      } else {
        localStorage.removeItem('smart-campus-auth');
        sessionStorage.setItem('smart-campus-session', 'true');
      }
      setUser({ id: 'local-user', fullName: 'Alex Morgan' });
      setLoggedIn(true);
      navigate('/');
      return true;
    } catch (error) {
      throw new Error(`Unable to save your sign-in. ${error.message}`);
    }
  };
  const logout = async () => {
    let logoutError;
    if (apiConfigured) {
      try {
        await authApi.logout();
      } catch (error) {
        logoutError = error;
        try {
          clearApiAccessToken();
        } catch (storageError) {
          logoutError = new Error(`${error.message} ${storageError.message}`);
        }
      }
    }
    try {
      localStorage.removeItem('smart-campus-auth');
      sessionStorage.removeItem('smart-campus-session');
    } catch (error) {
      if (!logoutError) logoutError = error;
    }
    setLoggedIn(false);
    setUser(null);
    navigate('/login');
    if (logoutError) notify(`You were signed out on this device, but backend sign-out reported: ${logoutError.message}`, 'error');
  };

  return (
    <Routes>
      <Route path="/login" element={authLoading ? <AuthLoading /> : loggedIn ? <Navigate to="/" replace /> : <LoginPage onLogin={login} error={authError} />} />
      <Route path="*" element={authLoading ? <AuthLoading /> : loggedIn ? (
        <div className="app-shell">
          <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} currentPath={location.pathname} unread={unreadCount} />
          <div className="main-column">
            <Topbar
              label={currentLabel}
              search={globalSearch}
              onSearch={setGlobalSearch}
              searchData={campus.data}
              onSearchSelect={(path) => { setGlobalSearch(''); navigate(path); }}
              onMenu={() => setSidebarOpen(true)}
              onNotifications={() => navigate('/notifications')}
              unread={unreadCount}
              onLogout={logout}
              userName={user?.fullName || 'Campus user'}
            />
            <main className="page-content" key={location.pathname}>
              {campus.loading && <div className="api-feedback" role="status"><span className="loading-spinner" /> Loading campus data from the backend…</div>}
              {campus.error && <div className="api-feedback api-feedback-error" role="alert"><span>{campus.error}</span><button className="button button-secondary button-small" onClick={() => campus.reload()}>Retry</button></div>}
              {campus.busy && <div className="save-indicator" role="status"><span className="loading-spinner" /> Saving changes…</div>}
              <Routes>
                <Route path="/" element={<Dashboard data={campus.data} notifications={campus.notifications} dashboard={campus.dashboard} navigate={navigate} />} />
                {Object.entries(moduleConfig).filter(([key]) => key !== 'bookings').map(([key, config]) => (
                  <Route
                    key={key}
                    path={`/${key === 'events' ? 'events' : key}`}
                    element={<ModulePage config={config} data={campus.data[key]} onChange={(next, message) => saveModule(key, next, message)} search={globalSearch} notify={notify} addNotification={addNotification} apiMode={apiConfigured} searchRecords={campus.searchRecords} registeredEvents={campus.registeredEvents} onRegisterEvent={async (event) => {
                      if (campus.registeredEvents.some((id) => String(id) === String(event.id))) {
                        notify('You’re already registered for this event.', 'error');
                        return;
                      }
                      try {
                        await campus.registerEvent(event.id);
                        notify(`You’re registered for ${event.name}`);
                        await addNotification('Event registration', `You registered for ${event.name}`, 'event');
                      } catch (error) {
                        notify(error.message, 'error');
                      }
                    }} key={key} />}
                  />
                ))}
                <Route path="/resource-booking" element={<BookingPage data={campus.data.bookings} resources={campus.resources} onChange={(next, message) => saveModule('bookings', next, message)} search={globalSearch} notify={notify} addNotification={addNotification} user={user} />} />
                <Route path="/booking-management" element={<BookingPage data={campus.data.bookings} resources={campus.resources} onChange={(next, message) => saveModule('bookings', next, message)} search={globalSearch} notify={notify} addNotification={addNotification} user={user} manage />} />
                <Route path="/notifications" element={<NotificationsPage notifications={campus.notifications} onChange={saveNotifications} notify={notify} />} />
                <Route path="/reports" element={<ReportsPage data={campus.data} apiMode={apiConfigured} notify={notify} />} />
                <Route path="/settings" element={<SettingsPage notify={notify} />} />
                <Route path="*" element={<NotFound navigate={navigate} />} />
              </Routes>
            </main>
          </div>
          {toast && <div className={`toast toast-${toast.type}`} role="status"><Icon name={toast.type === 'error' ? 'AlertCircle' : 'Check'} size={17} />{toast.message}</div>}
        </div>
      ) : <Navigate to="/login" replace />} />
    </Routes>
  );
}

function AuthLoading() {
  return <main className="auth-loading"><span className="loading-spinner" /> Checking your campus session…</main>;
}

function Sidebar({ open, onClose, currentPath, unread }) {
  return (
    <>
      {open && <button className="sidebar-backdrop" onClick={onClose} aria-label="Close navigation" />}
      <aside className={`sidebar ${open ? 'sidebar-open' : ''}`}>
        <Link className="brand" to="/" onClick={onClose}>
          <span className="brand-mark"><Activity size={21} /></span>
          <span className="brand-copy"><b>northstar</b><small>UNIVERSITY</small></span>
        </Link>
        <div className="workspace-select">
          <span className="workspace-avatar">N</span>
          <span className="workspace-copy"><b>Northstar University</b><small>Campus workspace</small></span>
          <ChevronDown size={15} />
        </div>
        <nav className="side-nav">
          {navigation.map((group) => (
            <div className="nav-group" key={group.section}>
              <p className="nav-section">{group.section}</p>
              {group.items.map((item) => (
                <Link
                  key={item.path}
                  to={item.path}
                  onClick={onClose}
                  className={`nav-link ${currentPath === item.path ? 'active' : ''}`}
                >
                  <Icon name={item.icon} size={18} />
                  <span>{item.label}</span>
                  {item.label === 'Notifications' && unread > 0 && <span className="nav-count">{unread}</span>}
                </Link>
              ))}
            </div>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="help-card">
            <div className="help-icon"><Sparkles size={16} /></div>
            <b>Need a hand?</b>
            <p>Our campus support team is here for you.</p>
            <a href="mailto:support@northstar.edu">Get support <ArrowRight size={13} /></a>
          </div>
          <Link className={`nav-link settings-link ${currentPath === '/settings' ? 'active' : ''}`} to="/settings" onClick={onClose}>
            <Settings size={18} /><span>Settings</span>
          </Link>
          <div className="sidebar-footer">© 2026 Northstar University</div>
        </div>
      </aside>
    </>
  );
}

function Topbar({ label, search, onSearch, searchData, onSearchSelect, onMenu, onNotifications, unread, onLogout, userName }) {
  const [userMenu, setUserMenu] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const searchInput = useRef(null);
  const initials = userName.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join('').toUpperCase();
  useEffect(() => {
    const handleShortcut = (event) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        setSearchOpen(true);
      }
    };
    window.addEventListener('keydown', handleShortcut);
    return () => window.removeEventListener('keydown', handleShortcut);
  }, []);
  useEffect(() => {
    if (searchOpen) searchInput.current?.focus();
  }, [searchOpen]);
  return (
    <header className="topbar">
      <div className="topbar-left">
        <button className="mobile-menu icon-button" onClick={onMenu} aria-label="Open navigation"><Menu size={20} /></button>
        <div className="breadcrumbs"><span>Campus</span><ChevronRight size={14} /><b>{label}</b></div>
      </div>
      <div className="topbar-actions">
        <div className="global-search-wrap">
          <div className={`global-search ${searchOpen ? 'mobile-search-open' : ''}`}>
            <Search className="desktop-search-icon" size={16} />
            <button type="button" className="mobile-search-toggle" onClick={() => setSearchOpen(!searchOpen)} aria-label="Open search"><Search size={17} /></button>
            <input ref={searchInput} value={search} onChange={(event) => onSearch(event.target.value)} placeholder="Search anything..." aria-label="Search current page" />
            <kbd>⌘ K</kbd>
            {search && <button type="button" className="search-clear" onClick={() => onSearch('')} aria-label="Clear search"><X size={14} /></button>}
          </div>
          {search.trim() && <GlobalSearchResults query={search} data={searchData} onSelect={onSearchSelect} />}
        </div>
        <button className="icon-button notification-button" aria-label="Notifications" onClick={onNotifications}>
          <Bell size={19} />{unread > 0 && <i />}
        </button>
        <span className="topbar-divider" />
        <div className="profile-wrap">
          <button className="profile-button" onClick={() => setUserMenu(!userMenu)} aria-expanded={userMenu}>
            <span className="avatar avatar-small">{initials || 'SC'}</span><span className="profile-copy"><b>{userName}</b><small>Campus member</small></span><ChevronDown size={14} />
          </button>
          {userMenu && <div className="profile-menu"><Link to="/settings" onClick={() => setUserMenu(false)}><Settings size={15} /> Settings</Link><button onClick={onLogout}><LogOut size={15} /> Sign out</button></div>}
        </div>
      </div>
    </header>
  );
}

function GlobalSearchResults({ query, data, onSelect }) {
  const term = query.toLowerCase().trim();
  const results = Object.entries(data).flatMap(([module, records]) => records
    .filter((record) => Object.values(record).some((value) => String(value).toLowerCase().includes(term)))
    .map((record) => ({
      module,
      record,
      label: record.name || record.resource || record.code || record.studentId || 'Campus record',
      detail: record.email || record.department || record.location || record.purpose || record.course || moduleConfig[module].title,
    }))).slice(0, 6);
  return <div className="global-results" role="listbox" aria-label="Campus search results">
    <span className="global-results-title">{results.length ? `${results.length} MATCHING RECORD${results.length === 1 ? '' : 'S'}` : 'NO MATCHES FOUND'}</span>
    {results.map(({ module, record, label, detail }) => <button key={`${module}-${record.id}`} role="option" onClick={() => onSelect(module === 'bookings' ? '/resource-booking' : `/${module}`)}><span className="global-result-icon"><Icon name={moduleConfig[module].icon} size={15} /></span><span><b>{label}</b><small>{detail} · {moduleConfig[module].title}</small></span><ArrowRight size={14} /></button>)}
    {!results.length && <p>Try a student, course, resource, or event name.</p>}
  </div>;
}

function PageHeading({ path, action, eyebrow }) {
  const [title, description] = pageMeta[path] || [path, 'Manage your campus workspace.'];
  return (
    <div className="page-heading">
      <div>
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h1>{title}</h1>
        <p>{description}</p>
      </div>
      {action}
    </div>
  );
}

function Dashboard({ data, notifications, dashboard, navigate }) {
  const counts = dashboard?.moduleCounts || {};
  const stats = [
    { label: 'Total students', value: Number(counts.students ?? data.students.length).toLocaleString(), change: 'Live', icon: 'GraduationCap', tone: 'blue', note: 'current records' },
    { label: 'Faculty members', value: Number(counts.faculty ?? data.faculty.length).toLocaleString(), change: 'Live', icon: 'UsersRound', tone: 'violet', note: 'current records' },
    { label: 'Courses in catalog', value: Number(counts.courses ?? data.courses.length).toLocaleString(), change: 'Live', icon: 'BookOpen', tone: 'cyan', note: 'current courses' },
    { label: 'Available spaces', value: String(data.classrooms.filter((room) => room.status === 'Available').length + data.laboratories.filter((room) => room.status === 'Available').length).padStart(2, '0'), change: 'Live', icon: 'PanelsTopLeft', tone: 'green', note: 'updated just now' },
  ];
  const upcoming = [...data.events].filter((event) => event.date >= todayDate()).sort((a, b) => a.date.localeCompare(b.date)).slice(0, 3);
  const noticeList = notifications.slice(0, 3);
  return (
    <>
      <PageHeading path="/" eyebrow={new Date().toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: '2-digit', year: 'numeric' }).toUpperCase()} action={<button className="button button-secondary" onClick={() => navigate('/reports')}><ChartNoAxesCombined size={16} /> View insights</button>} />
      <section className="welcome-banner">
        <div className="welcome-content">
          <span className="welcome-chip"><span className="live-dot" /> CAMPUS AT A GLANCE</span>
          <h2>A great day to move<br />your campus forward.</h2>
          <p>Everything you need to keep Northstar running smoothly, all in one place.</p>
          <button className="welcome-link" onClick={() => navigate('/reports')}>Explore campus insights <ArrowRight size={15} /></button>
        </div>
        <div className="welcome-art" aria-hidden="true">
          <div className="art-orbit orbit-one" /><div className="art-orbit orbit-two" />
          <div className="art-building"><div className="building-roof" /><div className="building-face"><span /><span /><span /><span /><span /><span /></div></div>
          <div className="art-sun" /><div className="art-cloud cloud-one" /><div className="art-cloud cloud-two" />
        </div>
        <div className="welcome-meta"><span><CalendarDays size={14} /> FALL SEMESTER</span><b>Week 13 <i>of 16</i></b><div className="semester-progress"><span /></div></div>
      </section>
      <section className="stats-grid">
        {stats.map((stat) => <StatCard key={stat.label} {...stat} />)}
      </section>
      <section className="dashboard-grid">
        <div className="panel activity-panel">
          <div className="panel-heading">
            <div><h3>Campus activity</h3><p>Engagement and bookings over time</p></div>
            <button className="select-button" onClick={() => navigate('/reports')}>Last 7 months <ChevronDown size={14} /></button>
          </div>
          <div className="chart-legend"><span><i className="legend-dot students-dot" /> Student engagement</span><span><i className="legend-dot bookings-dot" /> Resource bookings</span></div>
          <div className="chart-wrap">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={chartData} margin={{ top: 10, right: 7, left: -18, bottom: 0 }}>
                <defs>
                  <linearGradient id="studentsFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#5182ef" stopOpacity={0.17} /><stop offset="94%" stopColor="#5182ef" stopOpacity={0} /></linearGradient>
                  <linearGradient id="bookingsFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#79c8bf" stopOpacity={0.14} /><stop offset="94%" stopColor="#79c8bf" stopOpacity={0} /></linearGradient>
                </defs>
                <CartesianGrid vertical={false} stroke="#edf0f5" strokeDasharray="3 5" />
                <XAxis dataKey="month" axisLine={false} tickLine={false} tick={{ fill: '#9098a8', fontSize: 11 }} dy={10} />
                <YAxis axisLine={false} tickLine={false} tick={{ fill: '#9098a8', fontSize: 11 }} />
                <Tooltip contentStyle={{ border: '1px solid #ecedf2', borderRadius: 10, boxShadow: '0 8px 25px #18284612', fontSize: 12 }} />
                <Area type="monotone" dataKey="students" name="Student engagement" stroke="#5d83e8" strokeWidth={2.2} fill="url(#studentsFill)" />
                <Area type="monotone" dataKey="bookings" name="Resource bookings" stroke="#78bfb7" strokeWidth={2} fill="url(#bookingsFill)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
          <div className="chart-footnote"><span><span className="footnote-icon"><ArrowUpRight size={14} /></span><b>{data.bookings.length}</b> booking requests on file</span><button onClick={() => navigate('/reports')}>View report <ArrowRight size={14} /></button></div>
        </div>
        <div className="panel events-panel">
          <div className="panel-heading"><div><h3>Coming up</h3><p>Campus events this week</p></div><button className="subtle-icon" onClick={() => navigate('/events')} aria-label="View all events"><ArrowRight size={17} /></button></div>
          <div className="upcoming-list">
            {upcoming.map((event) => <div className="upcoming-item" key={event.id}><EventDate date={event.date} /><div className="upcoming-copy"><b>{event.name}</b><span><Clock3 size={12} /> {event.time} <span className="meta-separator">·</span> {event.location}</span></div></div>)}
          </div>
          <button className="panel-bottom-link" onClick={() => navigate('/events')}>Explore all events <ArrowRight size={14} /></button>
        </div>
      </section>
      <section className="dashboard-grid lower-grid">
        <div className="panel bookings-panel">
          <div className="panel-heading"><div><h3>Recent bookings</h3><p>Latest resource requests</p></div><button className="text-button" onClick={() => navigate('/booking-management')}>View all <ArrowRight size={14} /></button></div>
          <BookingTable data={data.bookings.slice(0, 3)} compact />
        </div>
        <div className="panel notice-panel">
          <div className="panel-heading"><div><h3>Latest updates</h3><p>Stay on top of campus activity</p></div><button className="subtle-icon" onClick={() => navigate('/notifications')} aria-label="All notifications"><ArrowRight size={17} /></button></div>
          <div className="mini-notices">
            {noticeList.map((item) => <div className="mini-notice" key={item.id}><span className={`notice-icon notice-${item.type}`}>{item.type === 'booking' ? <CalendarCheck size={16} /> : item.type === 'event' ? <CalendarDays size={16} /> : <Icon name={item.type === 'equipment' ? 'Wrench' : 'Sparkles'} size={16} />}</span><div><b>{item.title}</b><span>{item.detail}</span></div><small>{item.time}</small></div>)}
          </div>
        </div>
      </section>
      <div className="dashboard-footnote"><ShieldCheck size={14} /> Your campus data is private and secure <span>•</span> Last synced just now</div>
    </>
  );
}

function StatCard({ label, value, change, icon, tone, note }) {
  return <article className="stat-card"><div className="stat-top"><span>{label}</span><span className={`stat-icon ${tone}`}><Icon name={icon} size={18} /></span></div><div className="stat-value">{value}</div><div className="stat-bottom"><span className={`stat-change ${change === 'Live' ? 'change-live' : ''}`}>{change !== 'Live' && <ArrowUpRight size={13} />}{change}</span><span>{note}</span></div></article>;
}

function EventDate({ date }) {
  const value = new Date(`${date}T12:00:00`);
  return <div className="event-date"><span>{value.toLocaleDateString('en-US', { month: 'short' }).toUpperCase()}</span><b>{value.getDate()}</b></div>;
}

function useSearchShortcut() {
  const searchInput = useRef(null);
  useEffect(() => {
    const handleSlash = (event) => {
      const target = event.target;
      const isEditing = target instanceof HTMLElement
        && (['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName) || target.isContentEditable);
      if (event.key === '/' && !event.metaKey && !event.ctrlKey && !event.altKey && !isEditing) {
        event.preventDefault();
        searchInput.current?.focus();
      }
    };
    window.addEventListener('keydown', handleSlash);
    return () => window.removeEventListener('keydown', handleSlash);
  }, []);
  return searchInput;
}

function ModulePage({
  config, data, onChange, search, notify, addNotification, registeredEvents = [], onRegisterEvent,
  apiMode = false, searchRecords,
}) {
  const [query, setQuery] = useState('');
  const [filters, setFilters] = useState({});
  const [modal, setModal] = useState(null);
  const [page, setPage] = useState(1);
  const [remoteRecords, setRemoteRecords] = useState(data);
  const [searching, setSearching] = useState(false);
  const searchInput = useSearchShortcut();
  const IconComponent = config.icon;
  const searchTerms = [query, search].map((term) => term.toLowerCase().trim()).filter(Boolean);
  const searchKey = searchTerms.join('\u0000');
  const moduleKey = Object.keys(moduleConfig).find((key) => moduleConfig[key] === config);
  useEffect(() => {
    let active = true;
    if (!apiMode || !searchTerms.length) {
      setRemoteRecords(data);
      setSearching(false);
      return () => { active = false; };
    }
    setSearching(true);
    Promise.all(searchTerms.map((term) => searchRecords(moduleKey, term))).then((matches) => {
      if (!active) return;
      const common = matches.length > 1
        ? matches[0].filter((record) => matches.slice(1).every((list) => list.some((item) => String(item.id) === String(record.id))))
        : matches[0];
      setRemoteRecords(common);
    }).catch((error) => {
      if (active) notify(`Search failed: ${error.message}`, 'error');
    }).finally(() => {
      if (active) setSearching(false);
    });
    return () => { active = false; };
  }, [apiMode, data, moduleKey, notify, searchKey, searchRecords]);
  const sourceRecords = apiMode && searchTerms.length ? remoteRecords : data;
  const filterOptions = config.filters.map((field) => ({
    field,
    label: field === 'status' ? 'Status' : field.charAt(0).toUpperCase() + field.slice(1),
    values: [...new Set(data.map((item) => item[field]).filter(Boolean).map(String))].sort(),
  })).filter((filter) => filter.values.length > 0);
  const filtered = useMemo(() => sourceRecords.filter((item) => {
    const matchesText = searchTerms.every((term) => config.search.some((field) => String(item[field] ?? '').toLowerCase().includes(term)));
    const matchesFilters = filterOptions.every(({ field }) => !filters[field] || String(item[field]) === filters[field]);
    return matchesText && matchesFilters;
  }), [sourceRecords, searchKey, filters, config, filterOptions]);
  const pageSize = 8;
  const pageCount = Math.max(1, Math.ceil(filtered.length / pageSize));
  const currentPage = Math.min(page, pageCount);
  const rows = filtered.slice((currentPage - 1) * pageSize, currentPage * pageSize);
  useEffect(() => setPage(1), [searchKey, filters]);
  const addItem = async (values) => {
    const validationError = validateUnique(config, values, data);
    if (validationError) return validationError;
    if (!await onChange([{ ...values, id: createId() }, ...data], `${config.singular} added successfully`)) return false;
    setModal(null);
    await addNotification(`${config.singular} added`, values.name || values.code || values.studentId || values.assetId || config.singular, 'system');
    return true;
  };
  const saveItem = async (values) => {
    const validationError = validateUnique(config, values, data, modal.item.id);
    if (validationError) return validationError;
    if (!await onChange(data.map((item) => item.id === modal.item.id ? { ...values, id: item.id } : item), `${config.singular} updated successfully`)) return false;
    setModal(null);
    await addNotification(`${config.singular} updated`, values.name || values.code || values.studentId || values.assetId || config.singular, 'system');
    return true;
  };
  const removeItem = async (item) => {
    if (!window.confirm(`Delete “${item.name || item.resource || item.code}”? This cannot be undone.`)) return;
    if (!await onChange(data.filter((row) => row.id !== item.id), `${config.singular} deleted`)) return;
    await addNotification(`${config.singular} deleted`, item.name || item.code || item.studentId || item.assetId, 'system');
  };
  return (
    <>
      <PageHeading path={`/${config === moduleConfig.events ? 'events' : Object.keys(moduleConfig).find((key) => moduleConfig[key] === config)}`} eyebrow="CAMPUS MANAGEMENT"
        action={<button className="button button-primary" onClick={() => setModal({ mode: 'create' })}><Plus size={16} /> Add {config.singular}</button>} />
      {config === moduleConfig.events && <EventHighlights data={data} registeredEvents={registeredEvents} onRegister={onRegisterEvent} />}
      <div className="panel data-panel">
        <div className="data-toolbar">
          <div className="data-title"><span className="data-icon"><Icon name={IconComponent} size={18} /></span><div><h3>All {config.title.toLowerCase()}</h3><p>{searching ? 'Searching backend…' : `${filtered.length} ${filtered.length === 1 ? 'record' : 'records'}`}</p></div></div>
          <div className="toolbar-controls">
            <label className="table-search"><Search size={15} /><input ref={searchInput} placeholder={`Search ${config.title.toLowerCase()}...`} value={query} onChange={(event) => setQuery(event.target.value)} /><kbd>/</kbd></label>
            {filterOptions.map(({ field, label, values }) => <label className="filter-select" key={field}><Filter size={14} /><select aria-label={`Filter by ${label}`} value={filters[field] || ''} onChange={(event) => setFilters({ ...filters, [field]: event.target.value })}><option value="">All {label.toLowerCase()}</option>{values.map((option) => <option key={option}>{option}</option>)}</select><ChevronDown size={13} /></label>)}
          </div>
        </div>
        <div className="table-scroll"><table className="data-table"><thead><tr>{config.columns.map(([, label]) => <th key={label}>{label}</th>)}<th className="actions-heading">Actions</th></tr></thead>
          <tbody>{rows.map((item) => <tr key={item.id}>{config.columns.map(([field, label]) => <td key={field}>{field === 'status' ? <StatusBadge status={item[field]} /> : field === 'name' && config === moduleConfig.students ? <PersonCell name={item[field]} email={item.email} /> : label === 'Date' || field === 'date' ? formatDate(item[field]) : item[field]}</td>)}<td className="row-actions"><button title="Edit" aria-label={`Edit ${item.name || item.resource || item.code}`} onClick={() => setModal({ mode: 'edit', item })}><Icon name="Pencil" size={15} /></button><button title="Delete" aria-label={`Delete ${item.name || item.resource || item.code}`} onClick={() => removeItem(item)}><Icon name="Trash2" size={15} /></button></td></tr>)}</tbody>
        </table>{filtered.length === 0 && <EmptyState title="No records found" description="Try adjusting your search or filters." />}</div>
        <TablePagination total={filtered.length} page={currentPage} pageSize={pageSize} onPageChange={setPage} noun="records" />
      </div>
      {modal && <RecordModal config={config} mode={modal.mode} item={modal.item} onClose={() => setModal(null)} onSave={modal.mode === 'create' ? addItem : saveItem} validate={(values) => validateUnique(config, values, data, modal.item?.id)} />}
    </>
  );
}

function EventHighlights({ data, onRegister, registeredEvents }) {
  return <div className="event-highlights">{data.slice(0, 3).map((event) => {
    const registered = registeredEvents.includes(event.id);
    return <div className="event-highlight" key={event.id}><EventDate date={event.date} /><div className="highlight-copy"><span className="event-category">{event.category}</span><b>{event.name}</b><span><Clock3 size={13} /> {event.time} · {event.location}</span><small>{event.attendees} people going</small></div><button className="button button-secondary button-small" disabled={registered} onClick={() => onRegister(event)}>{registered ? 'Registered' : 'Register'} {!registered && <ArrowRight size={14} />}</button></div>;
  })}</div>;
}

function BookingPage({ data, resources, onChange, search, notify, addNotification, user, manage = false }) {
  const [modal, setModal] = useState(null);
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(1);
  const [statusFilter, setStatusFilter] = useState('');
  const searchInput = useSearchShortcut();
  const searchTerms = [query, search].map((term) => term.toLowerCase().trim()).filter(Boolean);
  const searchKey = searchTerms.join('\u0000');
  const visible = data.filter((row) => searchTerms.every((term) => Object.values(row).some((value) => String(value).toLowerCase().includes(term)))
    && (!statusFilter || row.status === statusFilter));
  const pageSize = 8;
  const pageCount = Math.max(1, Math.ceil(visible.length / pageSize));
  const currentPage = Math.min(page, pageCount);
  const rows = visible.slice((currentPage - 1) * pageSize, currentPage * pageSize);
  const availableResources = resources
    .filter((resource) => resource.status === 'AVAILABLE' && Number(resource.quantity) > 0)
    .map((resource) => `${resource.name} · ${resource.location}`);
  useEffect(() => setPage(1), [searchKey, statusFilter]);
  const formResources = [...new Set([...availableResources, modal?.item?.resource].filter(Boolean))];
  const createBooking = async (values) => {
    if (!await onChange([{ ...values, requestedBy: user?.fullName || values.requestedBy, id: createId() }, ...data], 'Booking request submitted')) return false;
    setModal(false);
    await addNotification('New booking request', `${values.resource} · requested by ${user?.fullName || values.requestedBy}`, 'booking');
    return true;
  };
  const updateBooking = async (values) => {
    const updated = data.map((item) => item.id === modal.item.id ? { ...values, id: item.id } : item);
    if (!await onChange(updated, 'Booking request updated')) return false;
    setModal(null);
    await addNotification('Booking updated', `${values.resource} · ${values.requestedBy}`, 'booking');
    return true;
  };
  const setStatus = async (item, status) => {
    if (status === 'Approved' && data.some((booking) => {
      if (booking.id === item.id || booking.resource !== item.resource || booking.date !== item.date
          || ['Declined', 'Cancelled'].includes(booking.status)) return false;
      const current = parseTimeRange(item.time);
      const other = parseTimeRange(booking.time);
      return current && other && current.start < other.end && current.end > other.start;
    })) {
      notify('This booking overlaps another pending or approved request.', 'error');
      return;
    }
    if (!await onChange(data.map((row) => row.id === item.id ? { ...row, status } : row), `Booking ${status.toLowerCase()}`)) return;
    await addNotification(`Booking ${status.toLowerCase()}`, `${item.resource} · ${item.requestedBy}`, 'booking');
  };
  const remove = async (item) => {
    const action = item.status === 'Approved' ? 'Cancel' : 'Delete';
    if (!window.confirm(`${action} booking for ${item.resource}?`)) return;
    if (!await onChange(data.filter((row) => row.id !== item.id), item.status === 'Approved' ? 'Booking cancelled' : 'Booking removed')) return;
    await addNotification(item.status === 'Approved' ? 'Booking cancelled' : 'Booking removed', `${item.resource} · ${item.requestedBy}`, 'booking');
  };
  const validateBooking = (values) => {
    if (!formResources.includes(values.resource)) return 'Choose an available campus resource.';
    const range = parseTimeRange(values.time);
    if (!range) return 'Enter a time range like 10:00 - 12:00.';
    if (range.end <= range.start) return 'The booking end time must be after its start time.';
    const conflict = data.some((booking) => {
      if (booking.id === modal?.item?.id || booking.resource !== values.resource || booking.date !== values.date
          || ['Declined', 'Cancelled'].includes(booking.status)) return false;
      const bookedRange = parseTimeRange(booking.time);
      return bookedRange && range.start < bookedRange.end && range.end > bookedRange.start;
    });
    if (conflict) return 'This resource already has a pending or approved booking during that time.';
    return null;
  };
  const pending = data.filter((item) => item.status === 'Pending').length;
  return (
    <>
      <PageHeading path={manage ? '/booking-management' : '/resource-booking'} eyebrow="CAMPUS RESOURCES" action={!manage && <button className="button button-primary" disabled={availableResources.length === 0} title={availableResources.length === 0 ? 'There are no available resources to book.' : undefined} onClick={() => setModal({ mode: 'create' })}><Plus size={16} /> New booking</button>} />
      {manage && <div className="booking-summary"><div className="summary-card"><span className="summary-label">Pending review</span><b>{pending}</b><span className="summary-note"><span className="live-dot" /> Needs your attention</span></div><div className="summary-card"><span className="summary-label">Approved requests</span><b>{data.filter((item) => item.status === 'Approved').length}</b><span className="summary-note">Across all resource types</span></div><div className="summary-card"><span className="summary-label">Total requests</span><b>{data.length}</b><span className="summary-note">Fall semester 2026</span></div></div>}
      {!manage && <BookingTips />}
      <div className="panel data-panel">
        <div className="data-toolbar"><div className="data-title"><span className="data-icon"><CalendarCheck size={18} /></span><div><h3>{manage ? 'All requests' : 'Recent requests'}</h3><p>{visible.length} {visible.length === 1 ? 'request' : 'requests'}</p></div></div><div className="toolbar-controls"><label className="table-search"><Search size={15} /><input ref={searchInput} placeholder="Search requests..." value={query} onChange={(event) => setQuery(event.target.value)} /><kbd>/</kbd></label>{manage && <label className="filter-select"><Filter size={14} /><select aria-label="Filter by booking status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="">All status</option>{['Pending', 'Approved', 'Declined', 'Cancelled'].map((status) => <option key={status}>{status}</option>)}</select><ChevronDown size={13} /></label>}</div></div>
        <div className="table-scroll"><BookingTable data={rows} manage={manage} onStatus={setStatus} onDelete={remove} onEdit={(item) => setModal({ mode: 'edit', item })} />{visible.length === 0 && <EmptyState title="No booking requests yet" description="New requests will appear here." />}</div>
        <TablePagination total={visible.length} page={currentPage} pageSize={pageSize} onPageChange={setPage} noun="requests" />
      </div>
      {modal && <RecordModal config={moduleConfig.bookings} mode={modal.mode} item={modal.item} defaults={{ status: 'Pending', requestedBy: user?.fullName || 'Alex Morgan' }} hiddenFields={['status', 'requestedBy']} fieldOptions={{ resource: formResources }} placeholders={{ time: 'e.g. 10:00 - 12:00' }} onClose={() => setModal(null)} onSave={modal.mode === 'create' ? createBooking : updateBooking} validate={validateBooking} />}
    </>
  );
}

function BookingTips() {
  return <div className="booking-tips"><span className="tips-icon"><Sparkles size={19} /></span><div><b>A space for every idea.</b><p>From classrooms to creative studios, request campus resources and we’ll take it from there.</p></div><div className="tips-stat"><b>24<span>/7</span></b><small>online requests</small></div></div>;
}

function BookingTable({ data, manage = false, onStatus, onDelete, onEdit }) {
  return <table className="data-table booking-table"><thead><tr><th>Resource</th><th>Date & time</th><th>Requested by</th><th>Purpose</th><th>Status</th>{manage && <th className="actions-heading">Actions</th>}</tr></thead>
    <tbody>{data.map((item) => <tr key={item.id}><td><span className="resource-cell"><span className="resource-icon"><Icon name={item.resource.toLowerCase().includes('lab') ? 'FlaskConical' : item.resource.toLowerCase().includes('camera') ? 'Camera' : 'PanelsTopLeft'} size={16} /></span><b>{item.resource}</b></span></td><td><span className="date-cell">{formatDate(item.date)}</span><small className="time-cell">{item.time}</small></td><td>{item.requestedBy}</td><td className="purpose-cell">{item.purpose}</td><td><StatusBadge status={item.status} /></td>{manage && <td className="row-actions manage-actions">{item.status === 'Pending' && <><button title="Edit booking" onClick={() => onEdit(item)} aria-label={`Edit booking for ${item.resource}`}><Pencil size={14} /></button><button className="approve-button" onClick={() => onStatus(item, 'Approved')} aria-label={`Approve ${item.resource}`}><Check size={15} /></button><button className="decline-button" onClick={() => onStatus(item, 'Declined')} aria-label={`Decline ${item.resource}`}><X size={15} /></button></>}{['Pending', 'Approved'].includes(item.status) && <button title={item.status === 'Approved' ? 'Cancel booking' : 'Delete booking'} onClick={() => onDelete(item)} aria-label={`${item.status === 'Approved' ? 'Cancel' : 'Delete'} booking for ${item.resource}`}><Icon name="Trash2" size={15} /></button>}</td>}</tr>)}</tbody>
  </table>;
}

function TablePagination({ total, page, pageSize, onPageChange, noun }) {
  const pageCount = Math.max(1, Math.ceil(total / pageSize));
  const first = total ? (page - 1) * pageSize + 1 : 0;
  const last = Math.min(page * pageSize, total);
  const start = Math.max(1, Math.min(page - 2, pageCount - 4));
  const pages = Array.from({ length: Math.min(5, pageCount) }, (_, index) => start + index);
  return <div className="table-footer">
    <span>Showing <b>{first}–{last}</b> of <b>{total}</b> {noun}</span>
    <div><button disabled={page === 1} aria-label="Previous page" onClick={() => onPageChange(page - 1)}><ChevronLeft size={15} /></button>
      {pages.map((number) => <button key={number} className={number === page ? 'page-current' : ''} aria-label={`Page ${number}`} aria-current={number === page ? 'page' : undefined} onClick={() => onPageChange(number)}>{number}</button>)}
      <button disabled={page === pageCount} aria-label="Next page" onClick={() => onPageChange(page + 1)}><ChevronRight size={15} /></button>
    </div>
  </div>;
}

function NotificationsPage({ notifications, onChange, notify }) {
  const [filter, setFilter] = useState('All updates');
  const visible = notifications.filter((item) => filter === 'All updates' || (filter === 'Unread' ? !item.read : item.type === filter.toLowerCase()));
  const markAll = async () => {
    if (await onChange(notifications.map((item) => ({ ...item, read: true })))) notify('All notifications marked as read');
  };
  const markRead = async (item) => {
    if (!item.read && await onChange(notifications.map((row) => row.id === item.id ? { ...row, read: true } : row))) {
      notify('Notification marked as read');
    }
  };
  const removeNotification = async (item) => {
    if (!window.confirm(`Delete notification “${item.title}”?`)) return;
    if (await onChange(notifications.filter((row) => row.id !== item.id))) notify('Notification deleted');
  };
  return (
    <>
      <PageHeading path="/notifications" eyebrow="YOUR CAMPUS INBOX" action={<button className="button button-secondary" onClick={markAll}><CheckCheck size={16} /> Mark all as read</button>} />
      <div className="notification-layout"><div className="panel notification-panel"><div className="notification-filters">{['All updates', 'Unread', 'Booking', 'Event', 'Equipment', 'System'].map((item) => <button key={item} className={filter === item ? 'filter-active' : ''} onClick={() => setFilter(item)}>{item}{item === 'Unread' && <span>{notifications.filter((n) => !n.read).length}</span>}</button>)}</div>
        <div className="notification-list">{visible.map((item) => <div key={item.id} className={`notification-row ${item.read ? '' : 'unread'}`}><button className="notification-open" onClick={() => markRead(item)} aria-label={`${item.read ? 'Read' : 'Mark as read'}: ${item.title}`}><span className={`notice-icon notice-${item.type}`}>{item.type === 'booking' ? <CalendarCheck size={17} /> : item.type === 'event' ? <CalendarDays size={17} /> : <Icon name={item.type === 'equipment' ? 'Wrench' : 'Sparkles'} size={17} />}</span><span className="notification-copy"><b>{item.title}</b><span>{item.detail}</span><small><Clock3 size={12} /> {item.time}</small></span>{!item.read && <i className="unread-dot" />}</button><button className="notification-delete" onClick={() => removeNotification(item)} aria-label={`Delete notification: ${item.title}`}><Trash2 size={15} /></button></div>)}
        {visible.length === 0 && <EmptyState title="You’re all caught up" description="No notifications in this view." />}</div></div>
        <aside className="notification-aside"><div className="notification-aside-icon"><Bell size={20} /></div><h3>Stay in the know</h3><p>Your notifications bring important campus updates, bookings and event activity together.</p><div className="aside-divider" /><div className="aside-count"><b>{notifications.filter((item) => !item.read).length}</b><span>unread updates</span></div></aside></div>
    </>
  );
}

function ReportsPage({ data, apiMode, notify }) {
  const [period, setPeriod] = useState('semester');
  const [report, setReport] = useState(null);
  const [loadingReport, setLoadingReport] = useState(false);
  const [exporting, setExporting] = useState(false);
  const periodKey = period;

  useEffect(() => {
    if (!apiMode) {
      setReport(null);
      return undefined;
    }
    let active = true;
    setLoadingReport(true);
    insightsApi.report(periodKey).then((result) => {
      if (active) setReport(result);
    }).catch((error) => {
      if (active) notify(`Unable to load report data: ${error.message}`, 'error');
    }).finally(() => {
      if (active) setLoadingReport(false);
    });
    return () => { active = false; };
  }, [apiMode, notify, periodKey]);

  const exportCsv = async () => {
    if (apiMode) {
      setExporting(true);
      try {
        const job = await insightsApi.createExport(periodKey);
        let status = job;
        for (let attempt = 0; attempt < 40 && !['completed', 'failed'].includes(String(status.status).toLowerCase()); attempt++) {
          await new Promise((resolve) => window.setTimeout(resolve, 500));
          status = await insightsApi.exportStatus(job.id);
        }
        if (String(status.status).toLowerCase() !== 'completed') {
          throw new Error(status.error || 'The report export did not finish in time.');
        }
        const { blob, filename } = await insightsApi.downloadExport(job.id);
        const downloadUrl = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = downloadUrl;
        link.download = filename;
        link.click();
        window.setTimeout(() => URL.revokeObjectURL(downloadUrl), 1000);
        notify('Report exported successfully');
      } catch (error) {
        notify(`Unable to export the report: ${error.message}`, 'error');
      } finally {
        setExporting(false);
      }
      return;
    }
    let downloadUrl;
    try {
      const lines = [['Module', 'Total records'], ...Object.entries(data).map(([key, rows]) => [moduleConfig[key]?.title || key, rows.length])];
      const csv = lines.map((row) => row.map((cell) => `"${String(cell).replaceAll('"', '""')}"`).join(',')).join('\n');
      downloadUrl = URL.createObjectURL(new Blob([csv], { type: 'text/csv' }));
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.download = 'northstar-campus-report.csv';
      link.click();
      notify('Report exported as CSV');
    } catch (error) {
      console.error('Unable to export campus report.', error);
      notify('Unable to export the report. Try again.', 'error');
    } finally {
      if (downloadUrl) URL.revokeObjectURL(downloadUrl);
    }
  };
  const reportCounts = report?.moduleCounts || {};
  const totals = [
    ['New students', Number(reportCounts.students ?? data.students.length).toLocaleString(), 'Live', 'GraduationCap'],
    ['Course enrollment', data.courses.reduce((total, course) => total + Number(course.enrolled || 0), 0).toLocaleString(), 'Live', 'BookOpen'],
    ['Available spaces', [...data.classrooms, ...data.laboratories].filter((space) => space.status === 'Available').length.toLocaleString(), 'Live', 'PanelsTopLeft'],
    ['Event registrations', data.events.reduce((total, event) => total + Number(event.attendees || 0), 0).toLocaleString(), 'Live', 'CalendarDays'],
  ];
  const reportChartData = period === 'week' ? chartData.slice(-1)
    : period === 'month' ? chartData.slice(-2)
      : period === 'semester' ? chartData.slice(-4) : chartData;
  return <><PageHeading path="/reports" eyebrow="CAMPUS ANALYTICS" action={<button className="button button-primary" onClick={exportCsv} disabled={exporting}>{exporting ? <><span className="button-spinner" /> Exporting…</> : <><Download size={16} /> Export report</>}</button>} />
    <div className="report-controls"><span><span className="report-live" /> {loadingReport ? 'Refreshing report…' : report?.generatedAt ? `Data updated ${new Date(report.generatedAt).toLocaleString()}` : 'Data updated just now'}</span><label><CalendarDays size={15} /><select value={period} onChange={(event) => setPeriod(event.target.value)}><option value="week">This week</option><option value="month">This month</option><option value="semester">This semester</option><option value="year">This academic year</option></select><ChevronDown size={14} /></label></div>
    <div className="report-stat-grid">{totals.map(([label, value, delta, icon]) => <StatCard key={label} label={label} value={value} change={delta} icon={icon} tone="blue" note="compared to last period" />)}</div>
    <div className="panel report-chart-panel"><div className="panel-heading"><div><h3>Campus engagement trends</h3><p>Student engagement and resource usage · {period.toLowerCase()}</p></div><button className="subtle-icon" onClick={exportCsv} aria-label="Export chart data"><Download size={16} /></button></div><div className="report-chart"><ResponsiveContainer width="100%" height="100%"><AreaChart data={reportChartData} margin={{ top: 12, right: 14, left: -16, bottom: 0 }}><defs><linearGradient id="reportFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#5182ef" stopOpacity={0.2} /><stop offset="100%" stopColor="#5182ef" stopOpacity={0} /></linearGradient></defs><CartesianGrid vertical={false} stroke="#edf0f5" strokeDasharray="3 5" /><XAxis dataKey="month" axisLine={false} tickLine={false} tick={{ fill: '#9098a8', fontSize: 12 }} dy={10} /><YAxis axisLine={false} tickLine={false} tick={{ fill: '#9098a8', fontSize: 12 }} /><Tooltip /><Area type="monotone" dataKey="students" name="Student engagement" stroke="#5d83e8" strokeWidth={2.5} fill="url(#reportFill)" /><Area type="monotone" dataKey="bookings" name="Resource bookings" stroke="#78bfb7" strokeWidth={2} fill="transparent" /></AreaChart></ResponsiveContainer></div></div>
    <div className="panel report-breakdown"><div className="panel-heading"><div><h3>Campus directory overview</h3><p>Current records across your workspace</p></div></div><div className="breakdown-grid">{Object.entries(data).map(([key, list]) => <div className="breakdown-item" key={key}><span><Icon name={moduleConfig[key].icon} size={17} />{moduleConfig[key].title}</span><b>{list.length.toLocaleString()}</b><span className="breakdown-arrow"><ArrowUpRight size={14} /> Active</span></div>)}</div></div>
  </>;
}

function SettingsPage({ notify }) {
  const [settings, setSettings] = useState(() => readCollection('settings', { institution: 'Northstar University', timezone: 'Eastern Time (ET)', emailNotifications: true, bookingApprovals: true, eventUpdates: false }));
  const update = (key, value) => setSettings((current) => ({ ...current, [key]: value }));
  const save = (event) => {
    event.preventDefault();
    try {
      writeCollection('settings', settings);
      notify('Your settings have been saved');
    } catch (error) {
      notify(error.message, 'error');
    }
  };
  return <><PageHeading path="/settings" eyebrow="WORKSPACE PREFERENCES" />
    <form className="settings-layout" onSubmit={save}><div className="settings-main">
      <div className="panel settings-section"><div className="settings-heading"><span className="settings-icon"><Icon name="Building2" size={18} /></span><div><h3>Workspace details</h3><p>Manage the basics for your campus workspace.</p></div></div><label className="settings-field">Institution name<input value={settings.institution} onChange={(event) => update('institution', event.target.value)} required /></label><label className="settings-field">Time zone<select value={settings.timezone} onChange={(event) => update('timezone', event.target.value)}><option>Eastern Time (ET)</option><option>Central Time (CT)</option><option>Mountain Time (MT)</option><option>Pacific Time (PT)</option><option>Coordinated Universal Time (UTC)</option></select></label></div>
      <div className="panel settings-section"><div className="settings-heading"><span className="settings-icon settings-icon-violet"><Bell size={18} /></span><div><h3>Email notifications</h3><p>Choose the updates you’d like to receive.</p></div></div><ToggleRow title="Campus updates" description="Important announcements and activity summaries." checked={settings.emailNotifications} onChange={(value) => update('emailNotifications', value)} /><ToggleRow title="Booking approvals" description="When a resource booking is approved or needs review." checked={settings.bookingApprovals} onChange={(value) => update('bookingApprovals', value)} /><ToggleRow title="Event updates" description="New events and registration reminders." checked={settings.eventUpdates} onChange={(value) => update('eventUpdates', value)} /></div>
      <div className="settings-save"><span>Changes are only saved on this device.</span><button className="button button-primary" type="submit"><Check size={16} /> Save changes</button></div>
    </div><aside className="panel settings-aside"><span className="settings-aside-mark"><ShieldCheck size={21} /></span><h3>Your campus, your settings.</h3><p>Preferences are saved locally on this device. Campus records and activity use the connected backend.</p><a href="mailto:support@northstar.edu">Contact campus support <ArrowRight size={14} /></a></aside></form>
  </>;
}

function ToggleRow({ title, description, checked, onChange }) {
  return <div className="toggle-row"><div><b>{title}</b><p>{description}</p></div><button type="button" role="switch" aria-checked={checked} className={`toggle ${checked ? 'toggle-on' : ''}`} onClick={() => onChange(!checked)}><span /></button></div>;
}

function RecordModal({ config, mode, item = {}, defaults = {}, hiddenFields = [], fieldOptions = {}, placeholders = {}, onClose, onSave, validate }) {
  const fields = config.fields.filter(([key]) => !hiddenFields.includes(key));
  const [values, setValues] = useState(() => Object.fromEntries(config.fields.map(([key]) => [key, item[key] ?? defaults[key] ?? ''])));
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const submit = async (event) => {
    event.preventDefault();
    if (fields.some(([key, , , required]) => required && String(values[key] ?? '').trim() === '')) {
      setError('Please complete all required fields.');
      return;
    }
    if (values.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(values.email)) {
      setError('Enter a valid email address.');
      return;
    }
    for (const [key, label, type] of fields) {
      if (type !== 'number' || values[key] === '') continue;
      const minimum = ['credits', 'capacity', 'quantity'].includes(key) ? 1 : 0;
      if (!Number.isFinite(Number(values[key])) || Number(values[key]) < minimum) {
        setError(`${label} must be ${minimum ? 'at least 1' : 'zero or more'}.`);
        return;
      }
    }
    if (mode === 'create' && values.date && values.date < todayDate()) {
      setError('Choose today or a future date.');
      return;
    }
    const validationError = validate?.(values);
    if (validationError) {
      setError(validationError);
      return;
    }
    setError('');
    setSaving(true);
    try {
      const result = await onSave(Object.fromEntries(Object.entries(values).map(([key, value]) => [key, ['credits', 'enrolled', 'capacity', 'quantity', 'attendees'].includes(key) && value !== '' ? Number(value) : value])));
      if (typeof result === 'string') setError(result);
    } catch (saveError) {
      setError(saveError.message);
    } finally {
      setSaving(false);
    }
  };
  return <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><section className="record-modal" role="dialog" aria-modal="true" aria-labelledby="modal-heading"><div className="modal-heading"><div><span className="eyebrow">{mode === 'create' ? 'NEW RECORD' : 'EDIT RECORD'}</span><h2 id="modal-heading">{mode === 'create' ? `Add ${config.singular}` : `Edit ${config.singular}`}</h2><p>Fields marked <span>*</span> are required.</p></div><button className="subtle-icon" onClick={onClose} aria-label="Close dialog"><X size={19} /></button></div>
    <form onSubmit={submit}><div className="form-grid">{fields.map(([key, label, type, required, options = []]) => {
      const choices = fieldOptions[key] || options;
      const isSelect = type === 'select' || Boolean(fieldOptions[key]);
      return <label className="form-field" key={key}>{label}{required && <span className="required-mark"> *</span>}{isSelect ? <select required={required} value={values[key]} onChange={(event) => { setError(''); setValues({ ...values, [key]: event.target.value }); }}><option value="" disabled>Select {label.toLowerCase()}</option>{choices.map((option) => <option key={option}>{option}</option>)}</select> : <input type={type} required={required} min={type === 'number' ? (['credits', 'capacity', 'quantity'].includes(key) ? 1 : 0) : type === 'date' && mode === 'create' ? todayDate() : undefined} value={values[key]} onChange={(event) => { setError(''); setValues({ ...values, [key]: event.target.value }); }} placeholder={placeholders[key] || (type === 'number' ? '0' : `Enter ${label.toLowerCase()}`)} />}</label>;
    })}</div>
    {error && <p className="form-error" role="alert">{error}</p>}<div className="modal-actions"><button type="button" className="button button-secondary" onClick={onClose} disabled={saving}>Cancel</button><button className="button button-primary" type="submit" disabled={saving}>{saving ? <><span className="button-spinner" /> Saving…</> : mode === 'create' ? <><Plus size={16} /> Create record</> : <><Check size={16} /> Save changes</>}</button></div></form></section></div>;
}

function StatusBadge({ status }) {
  const normalized = String(status || '').toLowerCase().replaceAll(' ', '-');
  return <span className={`status-badge status-${normalized}`}><i />{status}</span>;
}

function PersonCell({ name, email }) {
  const initials = name.split(' ').filter((part) => !['Dr.', 'Prof.'].includes(part)).slice(0, 2).map((part) => part[0]).join('');
  return <span className="person-cell"><span className="avatar table-avatar">{initials}</span><span><b>{name}</b><small>{email}</small></span></span>;
}

function EmptyState({ title, description }) {
  return <div className="empty-state"><span><Search size={19} /></span><b>{title}</b><p>{description}</p></div>;
}

function LoginPage({ onLogin, error: sessionError = '' }) {
  const [email, setEmail] = useState('admin@smartcampus.edu');
  const [password, setPassword] = useState('');
  const [remember, setRemember] = useState(true);
  const [error, setError] = useState(sessionError);
  const [submitting, setSubmitting] = useState(false);
  useEffect(() => setError(sessionError), [sessionError]);
  const submit = async (event) => {
    event.preventDefault();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) { setError('Enter a valid campus email address.'); return; }
    if (password.length < (apiConfigured ? 8 : 4)) { setError(`Password must be at least ${apiConfigured ? 8 : 4} characters.`); return; }
    setSubmitting(true);
    setError('');
    try {
      await onLogin(email.trim(), password, remember);
    } catch (loginError) {
      setError(loginError.message);
    } finally {
      setSubmitting(false);
    }
  };
  return <main className="login-page"><section className="login-visual"><div className="login-brand"><span className="brand-mark"><Activity size={21} /></span><span className="brand-copy"><b>northstar</b><small>UNIVERSITY</small></span></div><div className="login-visual-content"><span className="welcome-chip"><span className="live-dot" /> ONE CONNECTED CAMPUS</span><h1>Everything<br />campus. All in<br /><em>one place.</em></h1><p>A smarter, more connected campus starts here. Welcome back to your Northstar workspace.</p><div className="login-visual-foot"><div className="avatar-stack"><span>AM</span><span>MC</span><span>PO</span><span>+2k</span></div><span>Built for the people<br />who make campus.</span></div></div><div className="login-art" aria-hidden="true"><div className="login-art-sun" /><div className="login-art-building"><span /><span /><span /><span /><span /><span /><span /><span /></div><div className="login-art-ground" /></div><span className="login-copyright">© 2026 Northstar University</span></section>
    <section className="login-form-side"><div className="login-form-wrap"><span className="login-mobile-brand">NORTHSTAR UNIVERSITY</span><span className="eyebrow">YOUR CAMPUS, CONNECTED</span><h2>Welcome back</h2><p className="login-subtitle">Sign in to your campus workspace to continue.</p><form onSubmit={submit}><label className="login-label">Campus email<div className="login-input"><Icon name="Mail" size={17} /><input type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@university.edu" autoComplete="username" required /></div></label><label className="login-label">Password<div className="login-input"><Icon name="LockKeyhole" size={17} /><input type="password" value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Enter your password" autoComplete="current-password" required /></div></label><div className="login-options"><label><input type="checkbox" checked={remember} onChange={(event) => setRemember(event.target.checked)} /> <span>Remember me</span></label><button type="button" onClick={() => setError('Password resets are managed by your campus IT administrator.')}>Forgot password?</button></div>{error && <p className="form-error" role="alert">{error}</p>}<button className="button button-primary login-submit" type="submit" disabled={submitting}>{submitting ? <><span className="button-spinner" /> Connecting…</> : <>Sign in to campus <ArrowRight size={16} /></>}</button></form><div className="login-demo"><span className="demo-icon"><ShieldCheck size={15} /></span><span><b>Secure campus access</b><small>Sign in with an account registered in the campus system.</small></span></div><div className="login-secure"><ShieldCheck size={15} /> Secure campus access <span>·</span> Need help? <a href="mailto:support@northstar.edu">Contact support</a></div></div></section></main>;
}

function NotFound({ navigate }) {
  return <div className="not-found"><span className="eyebrow">PAGE NOT FOUND</span><h2>This campus corner is still being built.</h2><p>The page you’re looking for doesn’t exist or may have moved.</p><button className="button button-primary" onClick={() => navigate('/')}>Back to dashboard <ArrowRight size={15} /></button></div>;
}

function formatDate(value) {
  if (!value) return '—';
  const date = new Date(`${value}T12:00:00`);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
}

function readAuthenticated() {
  try {
    return localStorage.getItem('smart-campus-auth') === 'true'
      || sessionStorage.getItem('smart-campus-session') === 'true';
  } catch (error) {
    console.error('Unable to read the campus sign-in state.', error);
    return false;
  }
}

function safeHasApiToken() {
  try {
    return hasApiAccessToken();
  } catch (error) {
    console.error('Unable to verify the campus API session.', error);
    return false;
  }
}

function todayDate() {
  const now = new Date();
  const localDate = new Date(now.getTime() - now.getTimezoneOffset() * 60_000);
  return localDate.toISOString().slice(0, 10);
}

function validateUnique(config, values, records, ignoreId) {
  for (const field of config.unique || []) {
    const value = String(values[field] || '').trim().toLowerCase();
    if (!value) continue;
    if (records.some((record) => record.id !== ignoreId && String(record[field] || '').trim().toLowerCase() === value)) {
      const label = config.fields.find(([key]) => key === field)?.[1] || field;
      return `${label} already exists. Use a unique value.`;
    }
  }
  return null;
}

function parseTimeRange(value) {
  const match = String(value || '').trim().match(/^(\d{1,2}):(\d{2})\s*[–-]\s*(\d{1,2}):(\d{2})$/);
  if (!match) return null;
  const [, startHour, startMinute, endHour, endMinute] = match.map(Number);
  if (startHour > 23 || endHour > 23 || startMinute > 59 || endMinute > 59) return null;
  return { start: startHour * 60 + startMinute, end: endHour * 60 + endMinute };
}

export default App;
