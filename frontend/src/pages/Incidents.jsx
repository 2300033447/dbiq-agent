import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { AlertCircle, CheckCircle2, Search, ArrowRight } from 'lucide-react';

const Incidents = () => {
    const [incidents, setIncidents] = useState([]);
    const [loading, setLoading] = useState(true);
    const [expandedId, setExpandedId] = useState(null);

    useEffect(() => {
        fetchIncidents();
    }, []);

    const fetchIncidents = async () => {
        try {
            const { data } = await axios.get('/api/incidents');
            setIncidents(data);
        } catch (err) {
            console.error(err);
        } finally {
            setLoading(false);
        }
    };

    const resolveIncident = async (id) => {
        try {
            await axios.post(`/api/incidents/${id}/resolve`);
            fetchIncidents();
        } catch (err) {
            console.error(err);
        }
    };

    return (
        <div className="space-y-6 animate-fade-in w-full">
            <div className="flex justify-between items-center">
                <div>
                    <h1 className="text-3xl font-bold text-textMain tracking-tight">Incidents</h1>
                    <p className="text-textMuted mt-1">Review AI-detected performance anomalies</p>
                </div>
                <div className="relative">
                    <Search size={18} className="absolute left-3 top-1/2 -translate-y-1/2 text-textMuted" />
                    <input
                        type="text"
                        placeholder="Search incidents..."
                        className="bg-surface border border-surface/80 rounded-full py-2 pl-10 pr-4 text-sm text-textMain focus:outline-none focus:border-primary/50 w-64"
                    />
                </div>
            </div>

            <div className="bg-surface border border-surface/50 rounded-2xl overflow-hidden shadow-sm">
                <div className="overflow-x-auto w-full">
                    <table className="w-full text-left border-collapse min-w-max">
                        <thead>
                            <tr className="bg-surface/50 border-b border-surface text-textMuted text-xs uppercase tracking-wider">
                                <th className="py-4 px-6 font-semibold">Status</th>
                                <th className="py-4 px-6 font-semibold">Severity</th>
                                <th className="py-4 px-6 font-semibold">Title</th>
                                <th className="py-4 px-6 font-semibold">Detected At</th>
                                <th className="py-4 px-6 font-semibold text-right">Actions</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-surface">
                            {loading ? (
                                <tr><td colSpan="5" className="py-8 text-center text-textMuted">Loading...</td></tr>
                            ) : incidents.length === 0 ? (
                                <tr><td colSpan="5" className="py-8 text-center text-textMuted">No incidents found.</td></tr>
                            ) : (
                                incidents.map((inc) => (
                                    <React.Fragment key={inc.id}>
                                        <tr className="hover:bg-background/30 transition-colors group cursor-pointer" onClick={() => setExpandedId(expandedId === inc.id ? null : inc.id)}>
                                            <td className="py-4 px-6">
                                                {inc.status === 'OPEN' ? (
                                                    <span className="flex items-center gap-2 text-warning bg-warning/10 px-2.5 py-1 rounded-full text-xs font-medium w-max"><AlertCircle size={14} /> Open</span>
                                                ) : (
                                                    <span className="flex items-center gap-2 text-success bg-success/10 px-2.5 py-1 rounded-full text-xs font-medium w-max"><CheckCircle2 size={14} /> Resolved</span>
                                                )}
                                            </td>
                                            <td className="py-4 px-6">
                                                <span className={`text-xs font-bold tracking-wider px-2 py-1 rounded ${inc.severity === 'HIGH' || inc.severity === 'CRITICAL' ? 'text-error bg-error/10' : 'text-warning bg-warning/10'}`}>
                                                    {inc.severity}
                                                </span>
                                            </td>
                                            <td className="py-4 px-6 text-sm text-textMain font-medium">{inc.title}</td>
                                            <td className="py-4 px-6 text-sm text-textMuted">{new Date(inc.detectedAt).toLocaleString()}</td>
                                            <td className="py-4 px-6 text-right">
                                                <button className="text-primary hover:text-primary/80 transition-colors text-sm font-medium flex items-center justify-end gap-1 w-full">
                                                    Details <ArrowRight size={14} className={`transform transition-transform ${expandedId === inc.id ? 'rotate-90' : ''}`} />
                                                </button>
                                            </td>
                                        </tr>
                                        {expandedId === inc.id && (
                                            <tr className="bg-background/50 border-b border-surface">
                                                <td colSpan="5" className="px-6 py-6 pb-8">
                                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6 animate-fade-in pl-4 border-l-2 border-primary/30">
                                                        <div>
                                                            <h4 className="text-xs font-bold text-textMuted uppercase mb-2">Description</h4>
                                                            <p className="text-sm text-textMain leading-relaxed">{inc.description}</p>
                                                        </div>
                                                        <div>
                                                            <h4 className="text-xs font-bold text-textMuted uppercase mb-2">AI Summary & Mitigation</h4>
                                                            <p className="text-sm text-textMain leading-relaxed mb-4">{inc.aiSummary || 'No AI summary available.'}</p>
                                                            {inc.status === 'OPEN' && (
                                                                <button
                                                                    onClick={(e) => { e.stopPropagation(); resolveIncident(inc.id); }}
                                                                    className="bg-success hover:bg-success/90 text-white text-sm font-medium px-4 py-2 rounded-lg transition-all shadow-sm flex items-center gap-2"
                                                                >
                                                                    <CheckCircle2 size={16} /> Mark as Resolved
                                                                </button>
                                                            )}
                                                        </div>
                                                    </div>
                                                </td>
                                            </tr>
                                        )}
                                    </React.Fragment>
                                ))
                            )}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );
};

export default Incidents;
