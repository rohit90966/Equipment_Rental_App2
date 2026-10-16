import React, { useEffect, useState } from 'react';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { 
  ShieldCheck, 
  Users, 
  Tractor, 
  Calendar, 
  Activity, 
  AlertCircle,
  RefreshCw
} from 'lucide-react';

const AdminDashboard = () => {
  const { user } = useAuth();
  const [usersList, setUsersList] = useState([]);
  const [allBookings, setAllBookings] = useState([]);
  const [allEquipment, setAllEquipment] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    loadAdminData();
  }, []);

  const loadAdminData = async () => {
    setLoading(true);
    setError(null);
    try {
      // 1. Fetch Users: GET /api/users
      const uRes = await api.get('/users');
      setUsersList(uRes.data);

      // 2. Fetch Bookings: GET /api/bookings
      const bRes = await api.get('/bookings');
      setAllBookings(bRes.data);

      // 3. Fetch Equipment: GET /api/equipment
      const eqRes = await api.get('/equipment');
      setAllEquipment(eqRes.data);
    } catch (err) {
      console.error('Failed to load admin data:', err);
      setError('Could not retrieve platform management data. Verify ADMIN privileges.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-ivory text-charcoal-800 py-10">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-10">
        
        {/* Header Strip */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-6 border-b border-sage-200">
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-emerald-700 flex items-center gap-1.5">
              <ShieldCheck className="w-4 h-4 text-emerald-700" />
              Platform Administration
            </div>
            <h1 className="font-display text-3xl font-extrabold text-forest-900">
              System Health & Registry Oversight
            </h1>
            <p className="text-xs sm:text-sm text-charcoal-700/80">
              Live audit of registered operators, equipment inventory, and active rental contracts.
            </p>
          </div>

          <button
            onClick={loadAdminData}
            className="px-3.5 py-2 bg-white rounded-xl border border-sage-200 text-xs font-bold text-forest-900 hover:bg-sage-50 transition flex items-center gap-1.5 shadow-sm"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            Sync Platform Data
          </button>
        </div>

        {/* Global Statistics Cards */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle flex items-center gap-4">
            <div className="w-12 h-12 rounded-2xl bg-forest-900 text-lime-accent flex items-center justify-center">
              <Users className="w-6 h-6" />
            </div>
            <div>
              <div className="text-xs font-bold uppercase text-charcoal-700/60">Registered Accounts</div>
              <div className="font-display text-2xl font-black text-forest-900">{usersList.length}</div>
            </div>
          </div>

          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle flex items-center gap-4">
            <div className="w-12 h-12 rounded-2xl bg-emerald-700 text-ivory flex items-center justify-center">
              <Tractor className="w-6 h-6" />
            </div>
            <div>
              <div className="text-xs font-bold uppercase text-charcoal-700/60">Total Fleet Size</div>
              <div className="font-display text-2xl font-black text-forest-900">{allEquipment.length}</div>
            </div>
          </div>

          <div className="p-6 bg-white rounded-2xl border border-sage-200 shadow-subtle flex items-center gap-4">
            <div className="w-12 h-12 rounded-2xl bg-lime-accent text-forest-900 flex items-center justify-center">
              <Calendar className="w-6 h-6" />
            </div>
            <div>
              <div className="text-xs font-bold uppercase text-charcoal-700/60">Platform Bookings</div>
              <div className="font-display text-2xl font-black text-forest-900">{allBookings.length}</div>
            </div>
          </div>
        </div>

        {/* Users Table */}
        <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden">
          <div className="p-6 border-b border-sage-100 flex items-center justify-between">
            <h2 className="font-display text-lg font-bold text-forest-900">
              User Accounts Registry
            </h2>
            <span className="text-xs text-charcoal-700/60 font-semibold">{usersList.length} Users</span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                  <th className="py-3 px-6">ID</th>
                  <th className="py-3 px-6">Full Name</th>
                  <th className="py-3 px-6">Email Address</th>
                  <th className="py-3 px-6">Phone Number</th>
                  <th className="py-3 px-6">Assigned Role</th>
                  <th className="py-3 px-6">Registered Address</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-sage-100">
                {usersList.map((u) => (
                  <tr key={u.id} className="hover:bg-sage-50/40 transition">
                    <td className="py-3.5 px-6 font-bold text-forest-900">#{u.id}</td>
                    <td className="py-3.5 px-6 font-semibold text-forest-900">{u.fullName}</td>
                    <td className="py-3.5 px-6 text-charcoal-700">{u.email}</td>
                    <td className="py-3.5 px-6 text-charcoal-700">{u.phone || '—'}</td>
                    <td className="py-3.5 px-6">
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sage-100 text-forest-900">
                        {u.role}
                      </span>
                    </td>
                    <td className="py-3.5 px-6 text-charcoal-700/70 truncate max-w-xs">{u.address || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Global Bookings Audit */}
        <div className="bg-white rounded-3xl border border-sage-200 shadow-subtle overflow-hidden">
          <div className="p-6 border-b border-sage-100 flex items-center justify-between">
            <h2 className="font-display text-lg font-bold text-forest-900">
              Platform Booking Audit Trail
            </h2>
            <span className="text-xs text-charcoal-700/60 font-semibold">{allBookings.length} Contracts</span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-sage-50/70 text-charcoal-700/80 font-bold uppercase tracking-wider text-[10px] border-b border-sage-100">
                  <th className="py-3 px-6">Contract</th>
                  <th className="py-3 px-6">Equipment ID</th>
                  <th className="py-3 px-6">Renter ID</th>
                  <th className="py-3 px-6">Schedule Dates</th>
                  <th className="py-3 px-6">Total Value</th>
                  <th className="py-3 px-6">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-sage-100">
                {allBookings.map((b) => (
                  <tr key={b.id} className="hover:bg-sage-50/40 transition">
                    <td className="py-3.5 px-6 font-bold text-forest-900">#{b.id}</td>
                    <td className="py-3.5 px-6 font-medium text-forest-900">#{b.equipmentId}</td>
                    <td className="py-3.5 px-6 text-charcoal-700">#{b.renterId}</td>
                    <td className="py-3.5 px-6 text-charcoal-700">{b.startDate} to {b.endDate}</td>
                    <td className="py-3.5 px-6 font-bold text-forest-900">₹{b.totalAmount?.toLocaleString()}</td>
                    <td className="py-3.5 px-6">
                      <span className="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-100 text-emerald-800">
                        {b.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

      </div>
    </div>
  );
};

export default AdminDashboard;
