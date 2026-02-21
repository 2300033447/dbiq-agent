import { useState, useEffect } from 'react';
import axios from 'axios';
import { Activity, Database, AlertCircle, Clock, ServerCrash } from 'lucide-react';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer } from 'recharts';

const mockChartData = [
    { time: '10:00', queries: 4000, spills: 0 },
    { time: '10:05', queries: 3000, spills: 0 },
    { time: '10:10', queries: 2000, spills: 1 },
    { time: '10:15', queries: 2780, spills: 5 },
    { time: '10:20', queries: 1890, spills: 2 },
    { time: '10:25', queries: 2390, spills: 0 },
    { time: '10:30', queries: 3490, spills: 1 },
];

const StatCard = ({ title, value, icon: Icon, trend, trendUp, color }) => (
    <div className="bg-surface border border-surface/50 rounded-2xl p-6 transition-transform hover:-translate-y-1 hover:shadow-xl duration-300">
        <div className="flex justify-between items-start mb-4">
            <div className={`p-3 rounded-xl ${color}`}>
                <Icon size={24} className="text-white" />
            </div>
            {trend && (
                <span className={`text-sm font-medium ${trendUp ? 'text-success' : 'text-error'}`}>
                    {trendUp ? '↑' : '↓'} {trend}
                </span>
            )}
        </div>
        <h3 className="text-textMuted text-sm font-medium mb-1">{title}</h3>
        <h2 className="text-3xl font-bold text-textMain">{value}</h2>
    </div>
);

const Dashboard = () => {
    const [summary, setSummary] = useState(null);
    const [incidents, setIncidents] = useState([]);

    useEffect(() => {
        const fetchSummary = async () => {
            try {
                const { data } = await axios.get('/api/dashboard/summary');
                setSummary(data);
            } catch (err) {
                console.error("Failed to fetch summary:", err);
            }
        };

        fetchSummary();
    }, []);

    return (
        <div className="space-y-8 animate-fade-in">
            <div className="flex items-center justify-between">
                <div>
                    <h1 className="text-3xl font-bold text-textMain tracking-tight">Overview</h1>
                    <p className="text-textMuted mt-1">Real-time performance metrics</p>
                </div>
                <div className="flex gap-2">
                    <span className="px-3 py-1 bg-surface rounded-full text-xs font-medium text-textMuted flex items-center gap-2">
                        <span className="w-2 h-2 rounded-full bg-success animate-pulse"></span>
                        COMPUTE_WH Active
                    </span>
                </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
                <StatCard
                    title="Open Incidents"
                    value={summary?.openIncidents || '0'}
                    icon={AlertCircle}
                    color="bg-gradient-to-br from-error to-error/70"
                    trend="2 new"
                    trendUp={false}
                />
                <StatCard
                    title="Queries Monitored"
                    value={summary?.totalQueriesMonitored || '120,492'}
                    icon={Activity}
                    color="bg-gradient-to-br from-primary to-primary/70"
                    trend="12% vs last hr"
                    trendUp={true}
                />
                <StatCard
                    title="Credits Est (Today)"
                    value={`$${summary?.costEstimate || '42.50'}`}
                    icon={Database}
                    color="bg-gradient-to-br from-success to-success/70"
                />
                <StatCard
                    title="Active Warehouses"
                    value={summary?.activeWarehouses || '1'}
                    icon={ServerCrash}
                    color="bg-gradient-to-br from-warning to-warning/70"
                />
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 h-[400px]">
                {/* Chart */}
                <div className="lg:col-span-2 bg-surface border border-surface/50 rounded-2xl p-6 flex flex-col hover:shadow-lg transition-shadow duration-300">
                    <h3 className="text-lg font-bold text-textMain mb-6">Execution Volume vs Spills</h3>
                    <div className="flex-1 min-h-0">
                        <ResponsiveContainer width="100%" height="100%">
                            <LineChart data={mockChartData}>
                                <CartesianGrid strokeDasharray="3 3" stroke="#334155" opacity={0.5} />
                                <XAxis dataKey="time" stroke="#94A3B8" fontSize={12} tickMargin={10} />
                                <YAxis stroke="#94A3B8" fontSize={12} />
                                <Tooltip
                                    contentStyle={{ backgroundColor: '#1E293B', borderColor: '#334155', borderRadius: '8px', color: '#F8FAFC' }}
                                    itemStyle={{ color: '#F8FAFC' }}
                                />
                                <Line type="monotone" dataKey="queries" stroke="#3B82F6" strokeWidth={3} dot={{ r: 4, fill: '#3B82F6' }} activeDot={{ r: 6 }} />
                                <Line type="monotone" dataKey="spills" stroke="#EF4444" strokeWidth={3} dot={{ r: 4, fill: '#EF4444' }} />
                            </LineChart>
                        </ResponsiveContainer>
                    </div>
                </div>

                {/* Live Feed */}
                <div className="bg-surface border border-surface/50 rounded-2xl p-6 flex flex-col hover:shadow-lg transition-shadow duration-300">
                    <div className="flex items-center justify-between mb-6">
                        <h3 className="text-lg font-bold text-textMain">Live Incident Feed</h3>
                        <span className="flex h-3 w-3 relative">
                            <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-error opacity-75"></span>
                            <span className="relative inline-flex rounded-full h-3 w-3 bg-error"></span>
                        </span>
                    </div>
                    <div className="flex-1 overflow-y-auto space-y-4 pr-2">
                        {[1, 2, 3].map((_, i) => (
                            <div key={i} className="p-4 rounded-xl bg-background/50 border left-border border-l-4 border-l-error border-y-transparent border-r-transparent hover:bg-background transition-colors cursor-pointer">
                                <div className="flex justify-between items-start mb-1">
                                    <span className="text-sm font-semibold text-textMain">High Spillage detected</span>
                                    <span className="text-xs text-textMuted flex items-center gap-1"><Clock size={12} /> Just now</span>
                                </div>
                                <p className="text-xs text-textMuted line-clamp-2">Query QID-992 caused a 10MB remote spill in COMPUTE_WH.</p>
                            </div>
                        ))}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default Dashboard;
