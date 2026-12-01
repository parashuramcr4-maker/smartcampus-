export const navigation = [
  { section: 'OVERVIEW', items: [{ label: 'Dashboard', icon: 'LayoutDashboard', path: '/' }] },
  {
    section: 'CAMPUS DIRECTORY',
    items: [
      { label: 'Students', icon: 'GraduationCap', path: '/students' },
      { label: 'Faculty', icon: 'UsersRound', path: '/faculty' },
      { label: 'Courses', icon: 'BookOpen', path: '/courses' },
    ],
  },
  {
    section: 'CAMPUS RESOURCES',
    items: [
      { label: 'Classrooms', icon: 'PanelsTopLeft', path: '/classrooms' },
      { label: 'Laboratories', icon: 'FlaskConical', path: '/laboratories' },
      { label: 'Equipment', icon: 'Monitor', path: '/equipment' },
    ],
  },
  {
    section: 'CAMPUS LIFE',
    items: [
      { label: 'Campus Events', icon: 'CalendarDays', path: '/events' },
      { label: 'Resource Booking', icon: 'CalendarCheck', path: '/resource-booking' },
      { label: 'Booking Management', icon: 'ClipboardList', path: '/booking-management' },
    ],
  },
  {
    section: 'INSIGHTS',
    items: [
      { label: 'Notifications', icon: 'Bell', path: '/notifications' },
      { label: 'Reports', icon: 'ChartNoAxesCombined', path: '/reports' },
    ],
  },
];

export const moduleConfig = {
  students: {
    title: 'Students', singular: 'Student', description: 'Manage student profiles, enrollment and academic details.',
    icon: 'GraduationCap', search: ['name', 'email', 'studentId', 'course'],
    filters: ['status', 'course', 'year'], unique: ['studentId', 'email'],
    fields: [
      ['name', 'Full name', 'text', true], ['studentId', 'Student ID', 'text', true],
      ['email', 'Email address', 'email', true], ['course', 'Program', 'text', true],
      ['year', 'Year', 'select', true, ['1st Year', '2nd Year', '3rd Year', '4th Year']],
      ['status', 'Status', 'select', true, ['Active', 'On leave', 'Graduated']],
    ],
    columns: [['name', 'Student'], ['studentId', 'Student ID'], ['course', 'Program'], ['year', 'Year'], ['status', 'Status']],
  },
  faculty: {
    title: 'Faculty', singular: 'Faculty member', description: 'Keep faculty profiles, departments and teaching assignments up to date.',
    icon: 'UsersRound', search: ['name', 'email', 'department'],
    filters: ['status', 'department'], unique: ['email'],
    fields: [
      ['name', 'Full name', 'text', true], ['email', 'Email address', 'email', true],
      ['department', 'Department', 'text', true], ['role', 'Designation', 'text', true],
      ['office', 'Office', 'text', false], ['status', 'Status', 'select', true, ['Active', 'On leave']],
    ],
    columns: [['name', 'Faculty member'], ['department', 'Department'], ['role', 'Designation'], ['office', 'Office'], ['status', 'Status']],
  },
  courses: {
    title: 'Courses', singular: 'Course', description: 'Coordinate course catalog information and faculty assignments.',
    icon: 'BookOpen', search: ['code', 'name', 'department', 'instructor'],
    filters: ['department'], unique: ['code'],
    fields: [
      ['code', 'Course code', 'text', true], ['name', 'Course name', 'text', true],
      ['department', 'Department', 'text', true], ['instructor', 'Instructor', 'text', true],
      ['credits', 'Credits', 'number', true], ['enrolled', 'Enrolled students', 'number', true],
    ],
    columns: [['code', 'Course code'], ['name', 'Course name'], ['department', 'Department'], ['instructor', 'Instructor'], ['credits', 'Credits'], ['enrolled', 'Enrolled']],
  },
  classrooms: {
    title: 'Classrooms', singular: 'Classroom', description: 'Manage teaching spaces, capacity and classroom availability.',
    icon: 'PanelsTopLeft', search: ['name', 'building', 'type'],
    filters: ['status', 'building', 'type'], unique: ['name'],
    fields: [
      ['name', 'Room name', 'text', true], ['building', 'Building', 'text', true],
      ['capacity', 'Capacity', 'number', true], ['type', 'Room type', 'select', true, ['Lecture hall', 'Seminar room', 'Classroom', 'Auditorium']],
      ['equipment', 'Equipment', 'text', false], ['status', 'Availability', 'select', true, ['Available', 'In use', 'Maintenance']],
    ],
    columns: [['name', 'Room'], ['building', 'Building'], ['capacity', 'Capacity'], ['type', 'Type'], ['status', 'Availability']],
  },
  laboratories: {
    title: 'Laboratories', singular: 'Laboratory', description: 'Track lab spaces, specialist facilities and operational status.',
    icon: 'FlaskConical', search: ['name', 'building', 'specialization'],
    filters: ['status', 'building', 'specialization'], unique: ['name'],
    fields: [
      ['name', 'Laboratory name', 'text', true], ['building', 'Building', 'text', true],
      ['specialization', 'Specialization', 'text', true], ['capacity', 'Capacity', 'number', true],
      ['supervisor', 'Lab supervisor', 'text', true], ['status', 'Status', 'select', true, ['Available', 'In use', 'Maintenance']],
    ],
    columns: [['name', 'Laboratory'], ['specialization', 'Specialization'], ['building', 'Building'], ['supervisor', 'Supervisor'], ['status', 'Status']],
  },
  equipment: {
    title: 'Equipment', singular: 'Equipment item', description: 'Monitor campus equipment inventory and maintenance status.',
    icon: 'Monitor', search: ['name', 'assetId', 'location', 'category'],
    filters: ['status', 'category', 'location'], unique: ['assetId'],
    fields: [
      ['name', 'Equipment name', 'text', true], ['assetId', 'Asset ID', 'text', true],
      ['category', 'Category', 'text', true], ['location', 'Location', 'text', true],
      ['quantity', 'Quantity', 'number', true], ['status', 'Status', 'select', true, ['Available', 'In use', 'Maintenance']],
    ],
    columns: [['name', 'Equipment'], ['assetId', 'Asset ID'], ['category', 'Category'], ['location', 'Location'], ['quantity', 'Qty'], ['status', 'Status']],
  },
  events: {
    title: 'Campus Events', singular: 'Campus event', description: 'Discover activities, manage registrations and bring campus life together.',
    icon: 'CalendarDays', search: ['name', 'category', 'location'],
    filters: ['category'], unique: ['name'],
    fields: [
      ['name', 'Event name', 'text', true], ['date', 'Date', 'date', true],
      ['time', 'Time', 'time', true], ['location', 'Location', 'text', true],
      ['category', 'Category', 'select', true, ['Academic', 'Community', 'Career', 'Arts & culture', 'Sports']],
      ['attendees', 'Registered attendees', 'number', true],
    ],
    columns: [['name', 'Event'], ['date', 'Date'], ['time', 'Time'], ['location', 'Location'], ['category', 'Category'], ['attendees', 'Attendees']],
  },
  bookings: {
    title: 'Resource Booking', singular: 'Booking request', description: 'Request a campus space or resource for your next activity.',
    icon: 'CalendarCheck', search: ['resource', 'requestedBy', 'purpose'],
    fields: [
      ['resource', 'Resource', 'select', true, []], ['date', 'Date', 'date', true],
      ['time', 'Time range', 'text', true], ['requestedBy', 'Requested by', 'text', true],
      ['purpose', 'Purpose', 'text', true], ['status', 'Status', 'select', true, ['Pending', 'Approved', 'Declined']],
    ],
    columns: [['resource', 'Resource'], ['date', 'Date'], ['time', 'Time'], ['requestedBy', 'Requested by'], ['purpose', 'Purpose'], ['status', 'Status']],
  },
};

export const seedData = {
  students: [
    { id: 's1', name: 'Olivia Chen', studentId: 'STU-2024-0182', email: 'olivia.chen@northstar.edu', course: 'Computer Science', year: '3rd Year', status: 'Active' },
    { id: 's2', name: 'Ethan Williams', studentId: 'STU-2023-0094', email: 'ethan.w@northstar.edu', course: 'Business Analytics', year: '4th Year', status: 'Active' },
    { id: 's3', name: 'Amara Okafor', studentId: 'STU-2025-0241', email: 'amara.o@northstar.edu', course: 'Data Science', year: '2nd Year', status: 'Active' },
    { id: 's4', name: 'Noah Patel', studentId: 'STU-2024-0157', email: 'noah.p@northstar.edu', course: 'Computer Science', year: '3rd Year', status: 'On leave' },
    { id: 's5', name: 'Sofia Martinez', studentId: 'STU-2025-0318', email: 'sofia.m@northstar.edu', course: 'Design & Media', year: '1st Year', status: 'Active' },
    { id: 's6', name: 'James Park', studentId: 'STU-2023-0112', email: 'james.p@northstar.edu', course: 'Engineering', year: '4th Year', status: 'Active' },
  ],
  faculty: [
    { id: 'f1', name: 'Dr. Maya Thompson', email: 'm.thompson@northstar.edu', department: 'Computer Science', role: 'Associate Professor', office: 'North Hall 402', status: 'Active' },
    { id: 'f2', name: 'Prof. Daniel Kim', email: 'd.kim@northstar.edu', department: 'Engineering', role: 'Professor', office: 'Tech Center 218', status: 'Active' },
    { id: 'f3', name: 'Dr. Priya Sharma', email: 'p.sharma@northstar.edu', department: 'Business', role: 'Assistant Professor', office: 'West Wing 306', status: 'Active' },
    { id: 'f4', name: 'Prof. Lucas Green', email: 'l.green@northstar.edu', department: 'Arts & Design', role: 'Lecturer', office: 'Arts Building 112', status: 'On leave' },
  ],
  courses: [
    { id: 'c1', code: 'CS 301', name: 'Data Structures & Algorithms', department: 'Computer Science', instructor: 'Dr. Maya Thompson', credits: 4, enrolled: 86 },
    { id: 'c2', code: 'DS 210', name: 'Applied Data Science', department: 'Data Science', instructor: 'Prof. Daniel Kim', credits: 3, enrolled: 64 },
    { id: 'c3', code: 'BA 405', name: 'Strategic Business Analytics', department: 'Business', instructor: 'Dr. Priya Sharma', credits: 3, enrolled: 42 },
    { id: 'c4', code: 'EN 225', name: 'Sustainable Systems Design', department: 'Engineering', instructor: 'Prof. Daniel Kim', credits: 4, enrolled: 58 },
  ],
  classrooms: [
    { id: 'r1', name: 'North Hall 204', building: 'North Hall', capacity: 48, type: 'Seminar room', equipment: 'Projector, whiteboard', status: 'Available' },
    { id: 'r2', name: 'Innovation Auditorium', building: 'Innovation Center', capacity: 220, type: 'Lecture hall', equipment: 'AV system, lecture capture', status: 'In use' },
    { id: 'r3', name: 'West Wing 118', building: 'West Wing', capacity: 32, type: 'Classroom', equipment: 'Smart display', status: 'Available' },
  ],
  laboratories: [
    { id: 'l1', name: 'AI & Robotics Lab', building: 'Tech Center · 3F', specialization: 'Artificial Intelligence', capacity: 28, supervisor: 'Prof. Daniel Kim', status: 'Available' },
    { id: 'l2', name: 'Human-Computer Interaction Lab', building: 'North Hall · 1F', specialization: 'User experience research', capacity: 16, supervisor: 'Dr. Maya Thompson', status: 'In use' },
    { id: 'l3', name: 'Molecular Sciences Lab', building: 'Science Block · 2F', specialization: 'Molecular biology', capacity: 24, supervisor: 'Dr. Elena Rossi', status: 'Maintenance' },
  ],
  equipment: [
    { id: 'e1', name: 'MacBook Pro 14"', assetId: 'IT-00482', category: 'Computing', location: 'Media Lab', quantity: 12, status: 'Available' },
    { id: 'e2', name: 'Epson Projector EB-X49', assetId: 'AV-00109', category: 'Audio visual', location: 'North Hall 204', quantity: 1, status: 'Available' },
    { id: 'e3', name: 'Arduino Starter Kit', assetId: 'EN-00773', category: 'Electronics', location: 'AI & Robotics Lab', quantity: 18, status: 'In use' },
    { id: 'e4', name: '3D Printer — Ultimaker S3', assetId: 'EN-00311', category: 'Fabrication', location: 'Maker Space', quantity: 2, status: 'Maintenance' },
  ],
  events: [
    { id: 'ev1', name: 'Campus Innovation Showcase', date: '2026-12-04', time: '10:00', location: 'Innovation Center', category: 'Academic', attendees: 184 },
    { id: 'ev2', name: 'Winter Welcome Social', date: '2026-12-06', time: '17:30', location: 'University Green', category: 'Community', attendees: 236 },
    { id: 'ev3', name: 'Future Careers in Tech', date: '2026-12-08', time: '13:00', location: 'North Hall Auditorium', category: 'Career', attendees: 92 },
    { id: 'ev4', name: 'Student Arts Open Studio', date: '2026-12-10', time: '16:00', location: 'Arts Building', category: 'Arts & culture', attendees: 67 },
  ],
  bookings: [
    { id: 'b1', resource: 'North Hall 204', date: '2026-12-02', time: '10:00 – 12:00', requestedBy: 'Maya Thompson', purpose: 'CS 301 study session', status: 'Pending' },
    { id: 'b2', resource: 'AI & Robotics Lab', date: '2026-12-02', time: '13:00 – 15:30', requestedBy: 'Daniel Kim', purpose: 'Senior design workshop', status: 'Approved' },
    { id: 'b3', resource: 'Innovation Auditorium', date: '2026-12-04', time: '09:00 – 12:30', requestedBy: 'Campus Events', purpose: 'Innovation Showcase', status: 'Approved' },
    { id: 'b4', resource: 'Media Lab · Camera Kit', date: '2026-12-03', time: '14:00 – 16:00', requestedBy: 'Sofia Martinez', purpose: 'Arts project filming', status: 'Pending' },
  ],
};

export const initialNotifications = [
  { id: 'n1', title: 'Booking request needs review', detail: 'North Hall 204 · requested by Maya Thompson', time: '12 min ago', type: 'booking', read: false },
  { id: 'n2', title: 'New event registration', detail: 'Campus Innovation Showcase · +12 attendees', time: '1 hour ago', type: 'event', read: false },
  { id: 'n3', title: 'Equipment maintenance due', detail: '3D Printer — Ultimaker S3 · Maker Space', time: '3 hours ago', type: 'equipment', read: false },
  { id: 'n4', title: 'Welcome to the new semester', detail: 'Your campus dashboard is ready for fall 2026.', time: 'Yesterday', type: 'system', read: true },
];

export const chartData = [
  { month: 'Jun', students: 320, bookings: 180 }, { month: 'Jul', students: 390, bookings: 230 },
  { month: 'Aug', students: 360, bookings: 205 }, { month: 'Sep', students: 430, bookings: 280 },
  { month: 'Oct', students: 400, bookings: 248 }, { month: 'Nov', students: 510, bookings: 330 },
  { month: 'Dec', students: 468, bookings: 298 },
];
