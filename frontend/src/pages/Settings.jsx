import { useState } from 'react';
import { Settings as SettingsIcon, Save } from 'lucide-react';

const Settings = () => {
    const [spillThreshold, setSpillThreshold] = useState('10');
    const [queueThreshold, setQueueThreshold] = useState('5');
    const [saved, setSaved] = useState(false);

    const handleSave = (e) => {
        e.preventDefault();
        setSaved(true);
        setTimeout(() => setSaved(false), 3000);
    };

    return (
        <div className="max-w-4xl mx-auto space-y-8 animate-fade-in">
            <div>
                <h1 className="text-3xl font-bold text-textMain tracking-tight">System Settings</h1>
                <p className="text-textMuted mt-1">Configure monitor thresholds and guardrails</p>
            </div>

            <div className="bg-surface border border-surface/50 rounded-2xl p-8 shadow-sm">
                <div className="flex items-center gap-3 mb-6 pb-6 border-b border-surface">
                    <div className="p-3 bg-primary/10 rounded-xl text-primary">
                        <SettingsIcon size={24} />
                    </div>
                    <div>
                        <h2 className="text-lg font-bold text-textMain">Agent Thresholds</h2>
                        <p className="text-sm text-textMuted">Determine when the AI generates incidents based on Snowflake metrics.</p>
                    </div>
                </div>

                <form onSubmit={handleSave} className="space-y-6">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                        <div>
                            <label className="block text-sm font-medium text-textMain mb-2">Local Spill Threshold (MB)</label>
                            <input
                                type="number"
                                value={spillThreshold}
                                onChange={(e) => setSpillThreshold(e.target.value)}
                                className="w-full bg-background border border-surface/80 text-textMain px-4 py-2.5 rounded-xl focus:outline-none focus:border-primary/50 transition-colors"
                            />
                            <p className="text-xs text-textMuted mt-2">Any query spilling more than this locally will trigger a HIGH severity incident.</p>
                        </div>

                        <div>
                            <label className="block text-sm font-medium text-textMain mb-2">Warehouse Queue Time (Mins)</label>
                            <input
                                type="number"
                                value={queueThreshold}
                                onChange={(e) => setQueueThreshold(e.target.value)}
                                className="w-full bg-background border border-surface/80 text-textMain px-4 py-2.5 rounded-xl focus:outline-none focus:border-primary/50 transition-colors"
                            />
                            <p className="text-xs text-textMuted mt-2">If queries queue longer in the warehouse, an incident is created.</p>
                        </div>
                    </div>

                    <div className="pt-6 flex items-center justify-end gap-4 border-t border-surface">
                        {saved && <span className="text-sm text-success animate-fade-in">Settings saved successfully!</span>}
                        <button
                            type="submit"
                            className="bg-primary hover:bg-primary/90 text-white font-medium px-6 py-2.5 rounded-xl transition-all shadow-lg shadow-primary/20 hover:shadow-primary/40 flex items-center gap-2"
                        >
                            <Save size={18} /> Save Configurations
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default Settings;
