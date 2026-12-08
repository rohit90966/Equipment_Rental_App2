import React, { useEffect, useState, useCallback } from 'react';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { 
  ShieldCheck, 
  Users, 
  Tractor, 
  Calendar, 
  Activity, 
  AlertCircle,
  AlertTriangle,
  RefreshCw,
  Search,
  Filter,
  CheckCircle,
  XCircle,
  Clock,
  Layers,
  Database,
  Terminal,
  Send,
  Eye,
  ChevronLeft,
  ChevronRight,
  UserCheck,
  UserX,
  MapPin,
  CheckCircle2,
  FileText
} from 'lucide-react';

const AdminDashboard = () => {
  const { user } = useAuth();

  // Active Tab
  const [activeTab, setActiveTab] = useState('overview'); // 'overview' | 'users' | 'equipment' | 'bookings' | 'events' | 'dlt'

  // Global Platform Metrics
  const [stats, setStats] = useState(null);
  const [statsLoading, setStatsLoading] = useState(true);

  // Tab: Users State
  const [usersPage, setUsersPage] = useState({ content: [], totalPages: 0, totalElements: 0, number: 0 });
  const [usersSearch, setUsersSearch] = useState('');
  const [usersRole, setUsersRole] = useState('');
  const [usersLoading, setUsersLoading] = useState(false);

  // Tab: Equipment State
  const [equipmentPage, setEquipmentPage] = useState({ content: [], totalPages: 0, totalElements: 0, number: 0 });
  const [equipmentCategory, setEquipmentCategory] = useState('');
  const [equipmentLoading, setEquipmentLoading] = useState(false);

  // Tab: Bookings State
  const [bookingsPage, setBookingsPage] = useState({ content: [], totalPages: 0, totalElements: 0, number: 0 });
  const [bookingStatusFilter, setBookingStatusFilter] = useState('');
  const [bookingsLoading, setBookingsLoading] = useState(false);

  // Tab: Operational Events State
  const [eventsPage, setEventsPage] = useState({ content: [], totalPages: 0, totalElements: 0, number: 0 });
  const [eventSeverity, setEventSeverity] = useState('');
  const [eventComponent, setEventComponent] = useState('');
  const [eventSearch, setEventSearch] = useState('');
  const [eventsLoading, setEventsLoading] = useState(false);
  const [selectedEventModal, setSelectedEventModal] = useState(null);

  // Tab: Kafka DLT State
  const [dltPage, setDltPage] = useState({ content: [], totalPages: 0, totalElements: 0, number: 0 });
  const [dltStatus, setDltStatus] = useState('');
  const [dltLoading, setDltLoading] = useState(false);
  const [selectedDltRecord, setSelectedDltRecord] = useState(null);
  const [resolveNote, setResolveNote] = useState('');
  const [actionSuccessMessage, setActionSuccessMessage] = useState(null);

  // Fetch Dashboard Statistics: GET /api/admin/stats
  const loadStats = useCallback(async () => {
    setStatsLoading(true);
    try {
      const res = await api.get('/admin/stats');
      setStats(res.data);
    } catch (err) {
      console.error('Failed to load platform stats:', err);
    } finally {
      setStatsLoading(false);
    }
  }, []);

  // Fetch Users: GET /api/admin/users
  const loadUsers = useCallback(async (page = 0) => {
    setUsersLoading(true);
    try {
      const params = { page, size: 10 };
      if (usersSearch.trim()) params.search = usersSearch.trim();
      if (usersRole) params.role = usersRole;

      const res = await api.get('/admin/users', { params });
      setUsersPage(res.data);
    } catch (err) {
      console.error('Failed to load users:', err);
    } finally {
      setUsersLoading(false);
    }
  }, [usersSearch, usersRole]);

  // Fetch Equipment: GET /api/admin/equipment
  const loadEquipment = useCallback(async (page = 0) => {
    setEquipmentLoading(true);
    try {
      const params = { page, size: 10 };
      if (equipmentCategory) params.category = equipmentCategory;

      const res = await api.get('/admin/equipment', { params });
      setEquipmentPage(res.data);
    } catch (err) {
      console.error('Failed to load equipment:', err);
    } finally {
      setEquipmentLoading(false);
    }
  }, [equipmentCategory]);

  // Fetch Bookings: GET /api/admin/bookings
  const loadBookings = useCallback(async (page = 0) => {
    setBookingsLoading(true);
    try {
      const params = { page, size: 10 };
      if (bookingStatusFilter) params.status = bookingStatusFilter;

      const res = await api.get('/admin/bookings', { params });
      setBookingsPage(res.data);
    } catch (err) {
      console.error('Failed to load bookings:', err);
    } finally {
      setBookingsLoading(false);
    }
  }, [bookingStatusFilter]);

  // Fetch Operational Events: GET /api/admin/events
  const loadEvents = useCallback(async (page = 0) => {
    setEventsLoading(true);
    try {
      const params = { page, size: 12 };
      if (eventSeverity) params.severity = eventSeverity;
      if (eventComponent.trim()) params.component = eventComponent.trim();
      if (eventSearch.trim()) params.search = eventSearch.trim();

      const res = await api.get('/admin/events', { params });
      setEventsPage(res.data);
    } catch (err) {
      console.error('Failed to load operational events:', err);
    } finally {
      setEventsLoading(false);
    }
  }, [eventSeverity, eventComponent, eventSearch]);

  // Fetch Kafka DLT Records: GET /api/admin/kafka/dlt
  const loadDlt = useCallback(async (page = 0) => {
    setDltLoading(true);
    try {
      const params = { page, size: 10 };
      if (dltStatus) params.status = dltStatus;

      const res = await api.get('/admin/kafka/dlt', { params });
      setDltPage(res.data);
    } catch (err) {
      console.error('Failed to load DLT records:', err);
    } finally {
      setDltLoading(false);
    }
  }, [dltStatus]);

  // Initial load
  useEffect(() => {
    loadStats();
  }, [loadStats]);

  // Trigger tab data when switching tabs
  useEffect(() => {
    if (activeTab === 'users') loadUsers(0);
    if (activeTab === 'equipment') loadEquipment(0);
    if (activeTab === 'bookings') loadBookings(0);
    if (activeTab === 'events') loadEvents(0);
    if (activeTab === 'dlt') loadDlt(0);
  }, [activeTab, loadUsers, loadEquipment, loadBookings, loadEvents, loadDlt]);

  // Show transient success message
  const triggerMessage = (msg) => {
    setActionSuccessMessage(msg);
    setTimeout(() => setActionSuccessMessage(null), 4000);
  };

  // User Actions: Enable/Disable
  const handleToggleUserEnabled = async (targetUser) => {
    const isEnabling = !targetUser.enabled;
    const endpoint = isEnabling ? `/admin/users/${targetUser.id}/enable` : `/admin/users/${targetUser.id}/disable`;
    try {
      await api.put(endpoint);
      triggerMessage(`User #${targetUser.id} (${targetUser.email}) successfully ${isEnabling ? 'enabled' : 'disabled'}.`);
      loadUsers(usersPage.number);
      loadStats();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to update user status.');
    }
  };

  // User Action: Update Role (FARMER <-> EQUIPMENT_OWNER)
  const handleUpdateUserRole = async (targetUser, newRole) => {
    if (!window.confirm(`Change role of ${targetUser.email} to ${newRole}?`)) return;
    try {
      await api.put(`/admin/users/${targetUser.id}/role`, null, {
        params: { newRole },
      });
      triggerMessage(`Updated role of ${targetUser.email} to ${newRole}.`);
      loadUsers(usersPage.number);
      loadStats();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to change user role.');
    }
  };

  // Kafka DLT Action: Replay
  const handleReplayDlt = async (recordId) => {
    try {
      await api.post(`/admin/kafka/dlt/${recordId}/replay`);
      triggerMessage(`DLT record #${recordId} marked as replayed.`);
      loadDlt(dltPage.number);
      loadStats();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to replay DLT record.');
    }
  };

  // Kafka DLT Action: Resolve
  const handleResolveDlt = async (recordId) => {
    try {
      await api.post(`/admin/kafka/dlt/${recordId}/resolve`, null, {
        params: { note: resolveNote || 'Resolved by admin' },
      });
      triggerMessage(`DLT record #${recordId} marked as resolved.`);
      setSelectedDltRecord(null);
      setResolveNote('');
      loadDlt(dltPage.number);
      loadStats();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to resolve DLT record.');
    }
  };

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-8">
        
        {/* Header Strip */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-6 border-b border-sage-200">
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-emerald-700 flex items-center gap-1.5">
              <ShieldCheck className="w-4 h-4 text-emerald-700" />
              Platform Administration & Operations
            </div>
            <h1 className="font-display text-3xl font-extrabold text-forest-900">
              System Command & Control Center
            </h1>
            <p className="text-xs sm:text-sm text-charcoal-700/80">
              Live audit of registered operators, equipment inventory, bookings, asynchronous Kafka pipelines, and operational health.
            </p>
          </div>

          <button
            onClick={() => {
              loadStats();
              if (activeTab === 'users') loadUsers(usersPage.number);
              if (activeTab === 'equipment') loadEquipment(equipmentPage.number);
              if (activeTab === 'bookings') loadBookings(bookingsPage.number);
              if (activeTab === 'events') loadEvents(eventsPage.number);
              if (activeTab === 'dlt') loadDlt(dltPage.number);
            }}
            className="px-3.5 py-2 bg-white rounded-xl border border-sage-200 text-xs font-bold text-forest-900 hover:bg-sage-50 transition flex items-center gap-1.5 shadow-sm self-start sm:self-auto"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            Refresh All
          </button>
        </div>

        {/* Transient Action Banner */}
        {actionSuccessMessage && (
          <div className="p-3.5 bg-emerald-50 text-emerald-900 text-xs rounded-2xl border border-emerald-200 flex items-center gap-2 animate-fadeIn">
            <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />
            <span className="font-semibold">{actionSuccessMessage}</span>
          </div>
        )}

        {/* Global Statistics Cards Strip */}
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4">
          <div className="p-4 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="flex items-center justify-between text-charcoal-700/60 mb-2">
              <span className="text-[10px] font-bold uppercase">Total Users</span>
              <Users className="w-4 h-4 text-emerald-700" />
            </div>
            <div className="font-display text-2xl font-black text-forest-900">
              {statsLoading ? '...' : (stats?.totalUsers ?? '—')}
            </div>
            <div className="text-[10px] text-charcoal-700/60 mt-0.5">
              {stats?.farmerCount ?? 0} farmers • {stats?.ownerCount ?? 0} owners
            </div>
          </div>

          <div className="p-4 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="flex items-center justify-between text-charcoal-700/60 mb-2">
              <span className="text-[10px] font-bold uppercase">Fleet Size</span>
              <Tractor className="w-4 h-4 text-emerald-700" />
            </div>
            <div className="font-display text-2xl font-black text-forest-900">
              {statsLoading ? '...' : (stats?.totalEquipment ?? '—')}
            </div>
            <div className="text-[10px] text-charcoal-700/60 mt-0.5">
              {stats?.availableEquipment ?? 0} available for rent
            </div>
          </div>

          <div className="p-4 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="flex items-center justify-between text-charcoal-700/60 mb-2">
              <span className="text-[10px] font-bold uppercase">Contracts</span>
              <Calendar className="w-4 h-4 text-emerald-700" />
            </div>
            <div className="font-display text-2xl font-black text-forest-900">
              {statsLoading ? '...' : (stats?.totalBookings ?? '—')}
            </div>
            <div className="text-[10px] text-charcoal-700/60 mt-0.5">
              {stats?.bookingsActive ?? 0} in active field use
            </div>
          </div>

          <div className="p-4 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="flex items-center justify-between text-charcoal-700/60 mb-2">
              <span className="text-[10px] font-bold uppercase">Awaiting Approval</span>
              <Clock className="w-4 h-4 text-amber-600" />
            </div>
            <div className="font-display text-2xl font-black text-forest-900">
              {statsLoading ? '...' : (stats?.bookingsPendingApproval ?? '—')}
            </div>
            <div className="text-[10px] text-charcoal-700/60 mt-0.5">
              {stats?.bookingsPendingPayment ?? 0} unpaid pending
            </div>
          </div>

          <div className="p-4 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="flex items-center justify-between text-charcoal-700/60 mb-2">
              <span className="text-[10px] font-bold uppercase">Operational Errors</span>
              <AlertTriangle className="w-4 h-4 text-amber-600" />
            </div>
            <div className="font-display text-2xl font-black text-forest-900">
              {statsLoading ? '...' : (stats?.errorEventsCount ?? 0)}
            </div>
            <div className="text-[10px] text-charcoal-700/60 mt-0.5">
              Logged in operational events
            </div>
          </div>

          <div className="p-4 bg-white rounded-2xl border border-sage-200 shadow-subtle">
            <div className="flex items-center justify-between text-charcoal-700/60 mb-2">
              <span className="text-[10px] font-bold uppercase">Kafka DLT Queue</span>
              <Terminal className="w-4 h-4 text-emerald-700" />
            </div>
            <div className="font-display text-2xl font-black text-forest-900">
              {statsLoading ? '...' : (stats?.pendingDltCount ?? 0)}
            </div>
            <div className="text-[10px] text-charcoal-700/60 mt-0.5">
              Dead-letter messages
            </div>
          </div>
        </div>

        {/* Tab Navigation Strip */}
        <div className="flex overflow-x-auto pb-1 gap-2 border-b border-sage-200 text-xs font-bold">
          {[
            { id: 'overview', label: 'Dashboard Overview', icon: Activity },
            { id: 'users', label: 'User Directory', icon: Users, count: stats?.totalUsers },
            { id: 'equipment', label: 'Fleet Inventory', icon: Tractor, count: stats?.totalEquipment },
            { id: 'bookings', label: 'Bookings Audit', icon: Calendar, count: stats?.totalBookings },
            { id: 'events', label: 'Operational Event Logs', icon: FileText, count: stats?.errorEventsCount },
            { id: 'dlt', label: 'Kafka Dead-Letter Queue', icon: Database, count: stats?.pendingDltCount },
          ].map((tab) => {
            const Icon = tab.icon;
            const isActive = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => setActiveTab(tab.id)}
                className={`px-4 py-2.5 rounded-xl transition flex items-center gap-2 whitespace-nowrap ${
                  isActive
                    ? 'bg-forest-900 text-ivory shadow-sm'
                    : 'bg-white border border-sage-200 text-charcoal-700 hover:text-forest-900 hover:bg-sage-50'
                }`}
              >
                <Icon className={`w-3.5 h-3.5 ${isActive ? 'text-lime-accent' : 'text-emerald-700'}`} />
                <span>{tab.label}</span>
                {tab.count != null && tab.count > 0 && (
                  <span className={`px-1.5 py-0.2 rounded-full text-[10px] ${
                    isActive ? 'bg-forest-800 text-lime-accent' : 'bg-sage-100 text-forest-900'
                  }`}>
                    {tab.count}
                  </span>
                )}
              </button>
            );
          })}
        </div>

        {/* ─── TAB 1: OVERVIEW ─── */}
        {activeTab === 'overview' && (
          <div className="space-y-6">
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              
              {/* User Breakdown Card */}
              <div className="bg-white rounded-3xl p-6 border border-sage-200 shadow-subtle space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="font-display font-bold text-base text-forest-900">User Demographics</h3>
                  <Users className="w-4 h-4 text-emerald-700" />
                </div>
                <div className="space-y-3 text-xs">
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Farmers (Renters)</span>
                    <span className="font-bold text-forest-900">{stats?.farmerCount ?? 0}</span>
                  </div>
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Equipment Owners</span>
                    <span className="font-bold text-forest-900">{stats?.ownerCount ?? 0}</span>
                  </div>
                  <div className="flex justify-between items-center py-2">
                    <span className="text-charcoal-700">Platform Administrators</span>
                    <span className="font-bold text-forest-900">{stats?.adminCount ?? 0}</span>
                  </div>
                </div>
                <button
                  onClick={() => setActiveTab('users')}
                  className="w-full py-2 bg-sage-50 hover:bg-sage-100 text-forest-900 font-bold text-xs rounded-xl transition"
                >
                  Manage User Directory →
                </button>
              </div>

              {/* Booking Lifecycle Distribution Card */}
              <div className="bg-white rounded-3xl p-6 border border-sage-200 shadow-subtle space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="font-display font-bold text-base text-forest-900">Contract Status Matrix</h3>
                  <Calendar className="w-4 h-4 text-emerald-700" />
                </div>
                <div className="space-y-3 text-xs">
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Awaiting Payment</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-800">
                      {stats?.bookingsPendingPayment ?? 0}
                    </span>
                  </div>
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Pending Owner Approval</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-blue-100 text-blue-800">
                      {stats?.bookingsPendingApproval ?? 0}
                    </span>
                  </div>
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Active Field Deployments</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-emerald-800">
                      {stats?.bookingsActive ?? 0}
                    </span>
                  </div>
                  <div className="flex justify-between items-center py-2">
                    <span className="text-charcoal-700">Completed Contracts</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sage-100 text-forest-900">
                      {stats?.bookingsCompleted ?? 0}
                    </span>
                  </div>
                </div>
                <button
                  onClick={() => setActiveTab('bookings')}
                  className="w-full py-2 bg-sage-50 hover:bg-sage-100 text-forest-900 font-bold text-xs rounded-xl transition"
                >
                  Audit All Bookings →
                </button>
              </div>

              {/* Infrastructure & Pipeline Card */}
              <div className="bg-white rounded-3xl p-6 border border-sage-200 shadow-subtle space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="font-display font-bold text-base text-forest-900">Pipeline & Reliability</h3>
                  <Activity className="w-4 h-4 text-emerald-700" />
                </div>
                <div className="space-y-3 text-xs">
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Kafka Broker Status</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-emerald-800 flex items-center gap-1">
                      <span className="w-1.5 h-1.5 rounded-full bg-emerald-600"></span>
                      Configured
                    </span>
                  </div>
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Dead-Letter Queue Pending</span>
                    <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                      (stats?.pendingDltCount ?? 0) > 0 ? 'bg-red-100 text-red-800' : 'bg-emerald-100 text-emerald-800'
                    }`}>
                      {stats?.pendingDltCount ?? 0} items
                    </span>
                  </div>
                  <div className="flex justify-between items-center py-2 border-b border-sage-100">
                    <span className="text-charcoal-700">Operational Log Records</span>
                    <span className="font-bold text-forest-900">
                      {stats?.errorEventsCount ?? 0} recorded
                    </span>
                  </div>
                  <div className="flex justify-between items-center py-2">
                    <span className="text-charcoal-700">Storage Provider</span>
                    <span className="font-bold text-forest-900">Supabase S3</span>
                  </div>
                </div>
                <button
                  onClick={() => setActiveTab('dlt')}
                  className="w-full py-2 bg-sage-50 hover:bg-sage-100 text-forest-900 font-bold text-xs rounded-xl transition"
                >
                  Inspect Dead-Letter Queue →
                </button>
              </div>

            </div>
          </div>
        )}

        {/* ─── TAB 2: USERS DIRECTORY ─── */}
        {activeTab === 'users' && (
          <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden space-y-4 p-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-sage-100">
              <div>
                <h2 className="font-display text-lg font-bold text-forest-900">User Accounts Management</h2>
                <p className="text-xs text-charcoal-700/70">
                  Search registered farmers and fleet owners. Soft-disable or change operator roles.
                </p>
              </div>

              {/* Filters */}
              <div className="flex flex-wrap items-center gap-2">
                <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
                  <Search className="w-3.5 h-3.5 text-emerald-700 shrink-0" />
                  <input
                    type="text"
                    value={usersSearch}
                    onChange={(e) => setUsersSearch(e.target.value)}
                    onKeyDown={(e) => e.key === 'Enter' && loadUsers(0)}
                    placeholder="Search name or email..."
                    className="w-40 bg-transparent p-2 text-xs text-charcoal-800 focus:outline-none"
                  />
                </div>

                <select
                  value={usersRole}
                  onChange={(e) => setUsersRole(e.target.value)}
                  className="bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                >
                  <option value="">All Roles</option>
                  <option value="FARMER">FARMER</option>
                  <option value="EQUIPMENT_OWNER">EQUIPMENT_OWNER</option>
                  <option value="ADMIN">ADMIN</option>
                </select>

                <button
                  onClick={() => loadUsers(0)}
                  className="px-3 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
                >
                  Filter
                </button>
              </div>
            </div>

            {/* Table */}
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3 px-4">ID</th>
                    <th className="py-3 px-4">Full Name</th>
                    <th className="py-3 px-4">Email</th>
                    <th className="py-3 px-4">Role</th>
                    <th className="py-3 px-4">Status</th>
                    <th className="py-3 px-4">Registered Region</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {usersLoading ? (
                    <tr>
                      <td colSpan={7} className="py-8 text-center text-charcoal-700/60">
                        Loading registered user accounts...
                      </td>
                    </tr>
                  ) : usersPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="py-8 text-center text-charcoal-700/60">
                        No user accounts found matching your query.
                      </td>
                    </tr>
                  ) : (
                    usersPage.content.map((u) => (
                      <tr key={u.id} className="hover:bg-sage-50/40 transition">
                        <td className="py-3.5 px-4 font-bold text-forest-900">#{u.id}</td>
                        <td className="py-3.5 px-4 font-semibold text-forest-900">{u.fullName}</td>
                        <td className="py-3.5 px-4 text-charcoal-700">{u.email}</td>
                        <td className="py-3.5 px-4">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            u.role === 'ADMIN'
                              ? 'bg-purple-100 text-purple-900'
                              : u.role === 'EQUIPMENT_OWNER'
                              ? 'bg-blue-100 text-blue-900'
                              : 'bg-emerald-100 text-emerald-900'
                          }`}>
                            {u.role}
                          </span>
                        </td>
                        <td className="py-3.5 px-4">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            u.enabled !== false
                              ? 'bg-emerald-100 text-emerald-800'
                              : 'bg-red-100 text-red-800'
                          }`}>
                            {u.enabled !== false ? 'Active' : 'Disabled'}
                          </span>
                        </td>
                        <td className="py-3.5 px-4 text-charcoal-700/70 truncate max-w-xs">
                          {[u.village, u.district, u.state].filter(Boolean).join(', ') || u.address || '—'}
                        </td>
                        <td className="py-3.5 px-4 text-right space-x-1.5 whitespace-nowrap">
                          {/* Disable / Enable Button */}
                          {u.role !== 'ADMIN' && (
                            <>
                              <button
                                onClick={() => handleToggleUserEnabled(u)}
                                className={`px-2.5 py-1 rounded-lg text-[11px] font-bold transition ${
                                  u.enabled !== false
                                    ? 'bg-red-50 hover:bg-red-100 text-red-700'
                                    : 'bg-emerald-50 hover:bg-emerald-100 text-emerald-800'
                                }`}
                              >
                                {u.enabled !== false ? 'Disable' : 'Enable'}
                              </button>

                              {/* Toggle Role Button */}
                              <button
                                onClick={() =>
                                  handleUpdateUserRole(
                                    u,
                                    u.role === 'FARMER' ? 'EQUIPMENT_OWNER' : 'FARMER'
                                  )
                                }
                                className="px-2.5 py-1 rounded-lg bg-sage-100 hover:bg-sage-200 text-forest-900 text-[11px] font-bold transition"
                              >
                                Set as {u.role === 'FARMER' ? 'Owner' : 'Farmer'}
                              </button>
                            </>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {/* Pagination Controls */}
            {usersPage.totalPages > 1 && (
              <div className="flex items-center justify-between pt-4 border-t border-sage-100 text-xs">
                <span className="text-charcoal-700/70">
                  Page {usersPage.number + 1} of {usersPage.totalPages} ({usersPage.totalElements} total)
                </span>
                <div className="flex gap-1.5">
                  <button
                    disabled={usersPage.number === 0}
                    onClick={() => loadUsers(usersPage.number - 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  <button
                    disabled={usersPage.number + 1 >= usersPage.totalPages}
                    onClick={() => loadUsers(usersPage.number + 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* ─── TAB 3: FLEET INVENTORY ─── */}
        {activeTab === 'equipment' && (
          <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden space-y-4 p-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-sage-100">
              <div>
                <h2 className="font-display text-lg font-bold text-forest-900">Fleet Inventory Audit</h2>
                <p className="text-xs text-charcoal-700/70">
                  Global listing of agricultural machinery registered across the platform.
                </p>
              </div>

              <div className="flex items-center gap-2">
                <select
                  value={equipmentCategory}
                  onChange={(e) => setEquipmentCategory(e.target.value)}
                  className="bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                >
                  <option value="">All Categories</option>
                  <option value="TRACTOR">Tractors</option>
                  <option value="HARVESTER">Harvesters</option>
                  <option value="TILLER">Tillers & Cultivators</option>
                  <option value="SEEDER">Seeders & Planters</option>
                  <option value="SPRAYER">Sprayers</option>
                  <option value="IRRIGATION">Irrigation Units</option>
                </select>

                <button
                  onClick={() => loadEquipment(0)}
                  className="px-3 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
                >
                  Apply Filter
                </button>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3 px-4">ID</th>
                    <th className="py-3 px-4">Machinery Name</th>
                    <th className="py-3 px-4">Category</th>
                    <th className="py-3 px-4">Daily Rate</th>
                    <th className="py-3 px-4">Owner</th>
                    <th className="py-3 px-4">GPS Coordinates</th>
                    <th className="py-3 px-4">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {equipmentLoading ? (
                    <tr>
                      <td colSpan={7} className="py-8 text-center text-charcoal-700/60">
                        Loading machinery inventory...
                      </td>
                    </tr>
                  ) : equipmentPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="py-8 text-center text-charcoal-700/60">
                        No machinery found.
                      </td>
                    </tr>
                  ) : (
                    equipmentPage.content.map((eq) => (
                      <tr key={eq.id} className="hover:bg-sage-50/40 transition">
                        <td className="py-3.5 px-4 font-bold text-forest-900">#{eq.id}</td>
                        <td className="py-3.5 px-4 font-semibold text-forest-900">{eq.name}</td>
                        <td className="py-3.5 px-4">
                          <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sage-100 text-forest-900">
                            {eq.category}
                          </span>
                        </td>
                        <td className="py-3.5 px-4 font-bold text-forest-900">₹{eq.dailyRate?.toLocaleString()}</td>
                        <td className="py-3.5 px-4 text-charcoal-700">Owner #{eq.ownerId}</td>
                        <td className="py-3.5 px-4 font-mono text-[11px] text-charcoal-700">
                          {eq.latitude && eq.longitude ? (
                            <span className="text-emerald-700 font-bold flex items-center gap-1">
                              <MapPin className="w-3 h-3" />
                              {eq.latitude.toFixed(4)}, {eq.longitude.toFixed(4)}
                            </span>
                          ) : (
                            <span className="text-charcoal-700/40 italic">Not set</span>
                          )}
                        </td>
                        <td className="py-3.5 px-4">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            eq.status === 'AVAILABLE' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'
                          }`}>
                            {eq.status}
                          </span>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {equipmentPage.totalPages > 1 && (
              <div className="flex items-center justify-between pt-4 border-t border-sage-100 text-xs">
                <span className="text-charcoal-700/70">
                  Page {equipmentPage.number + 1} of {equipmentPage.totalPages} ({equipmentPage.totalElements} total)
                </span>
                <div className="flex gap-1.5">
                  <button
                    disabled={equipmentPage.number === 0}
                    onClick={() => loadEquipment(equipmentPage.number - 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  <button
                    disabled={equipmentPage.number + 1 >= equipmentPage.totalPages}
                    onClick={() => loadEquipment(equipmentPage.number + 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* ─── TAB 4: BOOKINGS AUDIT ─── */}
        {activeTab === 'bookings' && (
          <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden space-y-4 p-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-sage-100">
              <div>
                <h2 className="font-display text-lg font-bold text-forest-900">Rental Contracts Audit Trail</h2>
                <p className="text-xs text-charcoal-700/70">
                  Inspect reservations across their payment and operational lifecycle stages.
                </p>
              </div>

              <div className="flex items-center gap-2">
                <select
                  value={bookingStatusFilter}
                  onChange={(e) => setBookingStatusFilter(e.target.value)}
                  className="bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                >
                  <option value="">All Statuses</option>
                  <option value="PENDING_PAYMENT">PENDING_PAYMENT</option>
                  <option value="PENDING">PENDING (Approval)</option>
                  <option value="APPROVED">APPROVED</option>
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="COMPLETED">COMPLETED</option>
                  <option value="CANCELLED">CANCELLED</option>
                  <option value="REJECTED">REJECTED</option>
                </select>

                <button
                  onClick={() => loadBookings(0)}
                  className="px-3 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
                >
                  Filter
                </button>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3 px-4">Contract #</th>
                    <th className="py-3 px-4">Equipment</th>
                    <th className="py-3 px-4">Renter ID</th>
                    <th className="py-3 px-4">Rental Duration</th>
                    <th className="py-3 px-4">Total Value</th>
                    <th className="py-3 px-4">Lifecycle State</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {bookingsLoading ? (
                    <tr>
                      <td colSpan={6} className="py-8 text-center text-charcoal-700/60">
                        Loading booking contracts...
                      </td>
                    </tr>
                  ) : bookingsPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="py-8 text-center text-charcoal-700/60">
                        No contracts found matching filter.
                      </td>
                    </tr>
                  ) : (
                    bookingsPage.content.map((b) => (
                      <tr key={b.id} className="hover:bg-sage-50/40 transition">
                        <td className="py-3.5 px-4 font-bold text-forest-900">#{b.id}</td>
                        <td className="py-3.5 px-4 font-medium text-forest-900">
                          {b.equipmentName || `Equipment #${b.equipmentId}`}
                        </td>
                        <td className="py-3.5 px-4 text-charcoal-700">Renter #{b.renterId}</td>
                        <td className="py-3.5 px-4 text-charcoal-700">
                          {b.startDate} to {b.endDate} ({b.totalDays} days)
                        </td>
                        <td className="py-3.5 px-4 font-bold text-forest-900">
                          ₹{b.totalAmount?.toLocaleString()}
                        </td>
                        <td className="py-3.5 px-4">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            b.status === 'ACTIVE'
                              ? 'bg-lime-100 text-forest-900'
                              : b.status === 'APPROVED'
                              ? 'bg-emerald-100 text-emerald-800'
                              : b.status === 'PENDING_PAYMENT'
                              ? 'bg-amber-100 text-amber-800'
                              : b.status === 'COMPLETED'
                              ? 'bg-sage-100 text-forest-900'
                              : 'bg-red-100 text-red-800'
                          }`}>
                            {b.status}
                          </span>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {bookingsPage.totalPages > 1 && (
              <div className="flex items-center justify-between pt-4 border-t border-sage-100 text-xs">
                <span className="text-charcoal-700/70">
                  Page {bookingsPage.number + 1} of {bookingsPage.totalPages} ({bookingsPage.totalElements} total)
                </span>
                <div className="flex gap-1.5">
                  <button
                    disabled={bookingsPage.number === 0}
                    onClick={() => loadBookings(bookingsPage.number - 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  <button
                    disabled={bookingsPage.number + 1 >= bookingsPage.totalPages}
                    onClick={() => loadBookings(bookingsPage.number + 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* ─── TAB 5: OPERATIONAL EVENT LOGS ─── */}
        {activeTab === 'events' && (
          <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden space-y-4 p-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-sage-100">
              <div>
                <h2 className="font-display text-lg font-bold text-forest-900">Database-Backed Operational Logs</h2>
                <p className="text-xs text-charcoal-700/70">
                  Persistent system audit trail recording critical actions, pipeline errors, and asynchronous workers.
                </p>
              </div>

              {/* Event Filters */}
              <div className="flex flex-wrap items-center gap-2">
                <div className="flex items-center bg-sage-50 rounded-xl px-3 border border-sage-200">
                  <Search className="w-3.5 h-3.5 text-emerald-700 shrink-0" />
                  <input
                    type="text"
                    value={eventSearch}
                    onChange={(e) => setEventSearch(e.target.value)}
                    onKeyDown={(e) => e.key === 'Enter' && loadEvents(0)}
                    placeholder="Search logs..."
                    className="w-36 bg-transparent p-2 text-xs text-charcoal-800 focus:outline-none"
                  />
                </div>

                <select
                  value={eventSeverity}
                  onChange={(e) => setEventSeverity(e.target.value)}
                  className="bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                >
                  <option value="">All Severities</option>
                  <option value="INFO">INFO</option>
                  <option value="WARN">WARN</option>
                  <option value="ERROR">ERROR</option>
                </select>

                <button
                  onClick={() => loadEvents(0)}
                  className="px-3 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
                >
                  Filter
                </button>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3 px-4">Timestamp</th>
                    <th className="py-3 px-4">Severity</th>
                    <th className="py-3 px-4">Component</th>
                    <th className="py-3 px-4">Operation</th>
                    <th className="py-3 px-4">Message</th>
                    <th className="py-3 px-4 text-right">Inspect</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {eventsLoading ? (
                    <tr>
                      <td colSpan={6} className="py-8 text-center text-charcoal-700/60">
                        Loading operational event logs...
                      </td>
                    </tr>
                  ) : eventsPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="py-8 text-center text-charcoal-700/60">
                        No operational events logged matching filters.
                      </td>
                    </tr>
                  ) : (
                    eventsPage.content.map((ev) => (
                      <tr key={ev.id} className="hover:bg-sage-50/40 transition">
                        <td className="py-3 px-4 font-mono text-[10px] text-charcoal-700 whitespace-nowrap">
                          {ev.createdAt ? new Date(ev.createdAt).toLocaleString() : '—'}
                        </td>
                        <td className="py-3 px-4">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            ev.severity === 'ERROR'
                              ? 'bg-red-100 text-red-800'
                              : ev.severity === 'WARN'
                              ? 'bg-amber-100 text-amber-800'
                              : 'bg-emerald-100 text-emerald-800'
                          }`}>
                            {ev.severity}
                          </span>
                        </td>
                        <td className="py-3 px-4 font-semibold text-forest-900">{ev.component}</td>
                        <td className="py-3 px-4 text-charcoal-700">{ev.operation}</td>
                        <td className="py-3 px-4 text-charcoal-700 max-w-sm truncate">{ev.message}</td>
                        <td className="py-3 px-4 text-right">
                          <button
                            onClick={() => setSelectedEventModal(ev)}
                            className="p-1.5 rounded-lg bg-sage-100 hover:bg-sage-200 text-forest-900 transition"
                          >
                            <Eye className="w-3.5 h-3.5" />
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {eventsPage.totalPages > 1 && (
              <div className="flex items-center justify-between pt-4 border-t border-sage-100 text-xs">
                <span className="text-charcoal-700/70">
                  Page {eventsPage.number + 1} of {eventsPage.totalPages} ({eventsPage.totalElements} total)
                </span>
                <div className="flex gap-1.5">
                  <button
                    disabled={eventsPage.number === 0}
                    onClick={() => loadEvents(eventsPage.number - 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  <button
                    disabled={eventsPage.number + 1 >= eventsPage.totalPages}
                    onClick={() => loadEvents(eventsPage.number + 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* ─── TAB 6: KAFKA DLT DEAD-LETTER QUEUE ─── */}
        {activeTab === 'dlt' && (
          <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden space-y-4 p-6">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-sage-100">
              <div>
                <h2 className="font-display text-lg font-bold text-forest-900">Kafka Dead-Letter Queue (DLT) Management</h2>
                <p className="text-xs text-charcoal-700/70">
                  Failed asynchronous Kafka email notification events persisted with sanitized metadata for operational review.
                </p>
              </div>

              <div className="flex items-center gap-2">
                <select
                  value={dltStatus}
                  onChange={(e) => setDltStatus(e.target.value)}
                  className="bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                >
                  <option value="">All Statuses</option>
                  <option value="PENDING">PENDING</option>
                  <option value="REPLAYED">REPLAYED</option>
                  <option value="RESOLVED">RESOLVED</option>
                  <option value="FAILED_REPLAY">FAILED_REPLAY</option>
                </select>

                <button
                  onClick={() => loadDlt(0)}
                  className="px-3 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
                >
                  Filter
                </button>
              </div>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                    <th className="py-3 px-4">DLT ID</th>
                    <th className="py-3 px-4">Topic</th>
                    <th className="py-3 px-4">Sanitized Recipient</th>
                    <th className="py-3 px-4">Failure Reason</th>
                    <th className="py-3 px-4">DLT Status</th>
                    <th className="py-3 px-4">Logged At</th>
                    <th className="py-3 px-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-sage-100">
                  {dltLoading ? (
                    <tr>
                      <td colSpan={7} className="py-8 text-center text-charcoal-700/60">
                        Loading dead-letter records...
                      </td>
                    </tr>
                  ) : dltPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="py-8 text-center text-charcoal-700/60">
                        Zero dead-letter events. Kafka pipeline is operating cleanly!
                      </td>
                    </tr>
                  ) : (
                    dltPage.content.map((dlt) => (
                      <tr key={dlt.id} className="hover:bg-sage-50/40 transition">
                        <td className="py-3.5 px-4 font-bold text-forest-900">#{dlt.id}</td>
                        <td className="py-3.5 px-4 font-mono text-[11px] text-charcoal-700">{dlt.topic}</td>
                        <td className="py-3.5 px-4 text-charcoal-700 font-medium">
                          {dlt.recipientEmail || '—'}
                        </td>
                        <td className="py-3.5 px-4 text-red-700 max-w-xs truncate">
                          {dlt.exceptionSummary || 'Delivery failure'}
                        </td>
                        <td className="py-3.5 px-4">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            dlt.status === 'PENDING'
                              ? 'bg-amber-100 text-amber-800'
                              : dlt.status === 'REPLAYED'
                              ? 'bg-blue-100 text-blue-800'
                              : dlt.status === 'RESOLVED'
                              ? 'bg-emerald-100 text-emerald-800'
                              : 'bg-red-100 text-red-800'
                          }`}>
                            {dlt.status}
                          </span>
                        </td>
                        <td className="py-3.5 px-4 font-mono text-[10px] text-charcoal-700 whitespace-nowrap">
                          {dlt.createdAt ? new Date(dlt.createdAt).toLocaleString() : '—'}
                        </td>
                        <td className="py-3.5 px-4 text-right space-x-1.5 whitespace-nowrap">
                          {dlt.status === 'PENDING' && (
                            <>
                              <button
                                onClick={() => handleReplayDlt(dlt.id)}
                                className="px-2.5 py-1 rounded-lg bg-emerald-50 hover:bg-emerald-100 text-emerald-800 font-bold text-[11px] transition"
                              >
                                Mark Replayed
                              </button>
                              <button
                                onClick={() => setSelectedDltRecord(dlt)}
                                className="px-2.5 py-1 rounded-lg bg-sage-100 hover:bg-sage-200 text-forest-900 font-bold text-[11px] transition"
                              >
                                Resolve
                              </button>
                            </>
                          )}
                          <button
                            onClick={() => setSelectedDltRecord(dlt)}
                            className="p-1 rounded-lg hover:bg-sage-100 text-charcoal-700 transition"
                          >
                            <Eye className="w-3.5 h-3.5" />
                          </button>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {dltPage.totalPages > 1 && (
              <div className="flex items-center justify-between pt-4 border-t border-sage-100 text-xs">
                <span className="text-charcoal-700/70">
                  Page {dltPage.number + 1} of {dltPage.totalPages} ({dltPage.totalElements} total)
                </span>
                <div className="flex gap-1.5">
                  <button
                    disabled={dltPage.number === 0}
                    onClick={() => loadDlt(dltPage.number - 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronLeft className="w-4 h-4" />
                  </button>
                  <button
                    disabled={dltPage.number + 1 >= dltPage.totalPages}
                    onClick={() => loadDlt(dltPage.number + 1)}
                    className="p-1.5 rounded-lg border border-sage-200 disabled:opacity-40 hover:bg-sage-50"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

      </div>

      {/* ─── MODAL: Operational Event Detail ─── */}
      {selectedEventModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-charcoal-900/60 backdrop-blur-sm">
          <div className="bg-white rounded-3xl max-w-xl w-full p-6 border border-sage-200 shadow-2xl space-y-4 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-sage-100">
              <h3 className="font-display font-bold text-base text-forest-900">
                Operational Event #{selectedEventModal.id}
              </h3>
              <button
                onClick={() => setSelectedEventModal(null)}
                className="text-charcoal-700/60 hover:text-charcoal-900 text-sm font-bold"
              >
                &times;
              </button>
            </div>

            <div className="space-y-3 text-xs">
              <div className="grid grid-cols-2 gap-2">
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Component</span>
                  <span className="font-semibold text-forest-900">{selectedEventModal.component}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Severity</span>
                  <span className="font-bold text-red-700">{selectedEventModal.severity}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Operation</span>
                  <span className="text-charcoal-700">{selectedEventModal.operation}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Correlation ID</span>
                  <span className="font-mono text-[11px] text-charcoal-700">{selectedEventModal.correlationId || '—'}</span>
                </div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block mb-1">Message</span>
                <p className="p-3 bg-sage-50 rounded-xl text-forest-900 font-medium">{selectedEventModal.message}</p>
              </div>

              {selectedEventModal.exceptionSummary && (
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block mb-1">Exception Summary</span>
                  <pre className="p-3 bg-red-50 text-red-900 rounded-xl font-mono text-[11px] whitespace-pre-wrap overflow-x-auto">
                    {selectedEventModal.exceptionSummary}
                  </pre>
                </div>
              )}
            </div>

            <div className="pt-3 border-t border-sage-100 flex justify-end">
              <button
                onClick={() => setSelectedEventModal(null)}
                className="px-4 py-2 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ─── MODAL: DLT Record Inspection & Resolution ─── */}
      {selectedDltRecord && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-charcoal-900/60 backdrop-blur-sm">
          <div className="bg-white rounded-3xl max-w-lg w-full p-6 border border-sage-200 shadow-2xl space-y-4 max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-3 border-b border-sage-100">
              <h3 className="font-display font-bold text-base text-forest-900">
                DLT Message #{selectedDltRecord.id}
              </h3>
              <button
                onClick={() => setSelectedDltRecord(null)}
                className="text-charcoal-700/60 hover:text-charcoal-900 text-sm font-bold"
              >
                &times;
              </button>
            </div>

            <div className="space-y-3 text-xs">
              <div className="grid grid-cols-2 gap-2">
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Topic</span>
                  <span className="font-mono text-[11px] text-forest-900">{selectedDltRecord.topic}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Status</span>
                  <span className="font-bold text-amber-700">{selectedDltRecord.status}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Recipient</span>
                  <span className="text-charcoal-700 font-semibold">{selectedDltRecord.recipientEmail || '—'}</span>
                </div>
                <div>
                  <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block">Event Type</span>
                  <span className="text-charcoal-700">{selectedDltRecord.eventType || '—'}</span>
                </div>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block mb-1">
                  Sanitized Payload Summary (PII Redacted)
                </span>
                <p className="p-3 bg-sage-50 rounded-xl text-forest-900 font-mono text-[11px]">
                  {selectedDltRecord.payloadSummary || 'No payload preview available.'}
                </p>
              </div>

              <div>
                <span className="text-[10px] uppercase font-bold text-charcoal-700/60 block mb-1">Error Trace</span>
                <pre className="p-3 bg-red-50 text-red-900 rounded-xl font-mono text-[11px] whitespace-pre-wrap">
                  {selectedDltRecord.exceptionSummary || 'Delivery failure'}
                </pre>
              </div>

              {selectedDltRecord.status === 'PENDING' && (
                <div>
                  <label className="block text-[11px] font-bold uppercase tracking-wider text-charcoal-700 mb-1">
                    Resolution Note (Optional)
                  </label>
                  <input
                    type="text"
                    value={resolveNote}
                    onChange={(e) => setResolveNote(e.target.value)}
                    placeholder="e.g. Email resent manually via support portal..."
                    className="w-full bg-sage-50 rounded-xl p-2 text-xs text-charcoal-800 border border-sage-200 focus:outline-none"
                  />
                </div>
              )}
            </div>

            <div className="pt-3 border-t border-sage-100 flex items-center justify-between">
              <button
                onClick={() => setSelectedDltRecord(null)}
                className="px-3 py-1.5 text-xs text-charcoal-700 hover:text-forest-900 font-bold"
              >
                Cancel
              </button>

              {selectedDltRecord.status === 'PENDING' && (
                <div className="flex gap-2">
                  <button
                    onClick={() => handleReplayDlt(selectedDltRecord.id)}
                    className="px-3 py-1.5 bg-emerald-700 text-ivory rounded-xl text-xs font-bold hover:bg-emerald-800 transition"
                  >
                    Mark Replayed
                  </button>
                  <button
                    onClick={() => handleResolveDlt(selectedDltRecord.id)}
                    className="px-3 py-1.5 bg-forest-900 text-ivory rounded-xl text-xs font-bold hover:bg-forest-800 transition"
                  >
                    Resolve Record
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      )}

    </div>
  );
};

export default AdminDashboard;
