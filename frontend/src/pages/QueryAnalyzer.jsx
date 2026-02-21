import { useState } from 'react';
import axios from 'axios';
import { Sparkles, AlertTriangle, CheckCircle2, Copy, Code, Zap, TrendingDown } from 'lucide-react';

const QueryAnalyzer = () => {
    const [sql, setSql] = useState('');
    const [analysis, setAnalysis] = useState(null);
    const [loading, setLoading] = useState(false);
    const [activeTab, setActiveTab] = useState('corrected');
    const [selectedMode, setSelectedMode] = useState('ALL');

    const analyzeQuery = async (mode) => {
        if (!sql.trim()) {
            alert('Please enter SQL');
            return;
        }
        setLoading(true);
        try {
            const { data } = await axios.post('/api/ai/analyze', { 
                sql, 
                mode: mode || selectedMode,
                dialect: 'snowflake'
            });
            setAnalysis(data);
            setActiveTab('corrected');
        } catch (err) {
            alert('Error: ' + (err.response?.data?.message || err.message));
        } finally {
            setLoading(false);
        }
    };

    const submitFeedback = async (rating) => {
        try {
            await axios.post('/api/ai/query-feedback', {
                original_sql: sql,
                accepted_sql: analysis?.optimized_sql || analysis?.corrected_sql,
                rating,
                notes: 'Submitted via Query Analyzer UI'
            });
            alert('✓ Feedback recorded');
        } catch (err) {
            console.error('Feedback error', err);
        }
    };

    const copyToClipboard = (text) => {
        navigator.clipboard.writeText(text);
        alert('Copied!');
    };

    const isDestructive = analysis?.riskFlags?.some(flag => flag.type === 'DESTRUCTIVE');

    return (
        <div className="min-h-screen bg-background text-textMain p-6">
            <div className="max-w-7xl mx-auto space-y-6">
                <div>
                    <h1 className="text-4xl font-bold mb-2">Query Analyzer</h1>
                    <p className="text-textSecondary">Deterministic correction + AI refinement for Snowflake SQL</p>
                </div>

                <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                    {/* Input Panel */}
                    <div className="lg:col-span-1 bg-surface border border-highlight rounded-lg overflow-hidden flex flex-col">
                        <div className="bg-surface border-b border-highlight px-4 py-3">
                            <h2 className="font-semibold flex items-center gap-2">
                                <Code size={18} className="text-accent" />
                                Input SQL
                            </h2>
                        </div>
                        <textarea
                            value={sql}
                            onChange={(e) => setSql(e.target.value)}
                            placeholder="SELECT * FROM employees WHERE..."
                            className="flex-1 p-4 bg-background text-textMain focus:outline-none font-mono text-sm resize-none"
                        />
                        <div className="border-t border-highlight p-4 space-y-2">
                            <label className="block text-sm font-semibold mb-2">Mode</label>
                            <select
                                value={selectedMode}
                                onChange={(e) => setSelectedMode(e.target.value)}
                                className="w-full p-2 bg-background border border-highlight rounded text-sm focus:outline-none"
                            >
                                <option value="RECTIFY">Rectify Only</option>
                                <option value="OPTIMIZE">Optimize Only</option>
                                <option value="PREDICT">Predict Only</option>
                                <option value="ALL">All (Recommended)</option>
                            </select>
                            <div className="space-y-2 mt-4">
                                <button
                                    onClick={() => analyzeQuery('ALL')}
                                    disabled={loading || !sql.trim()}
                                    className="w-full bg-accent hover:bg-accent-dark text-white font-bold py-2 px-4 rounded disabled:opacity-50 flex items-center justify-center gap-2"
                                >
                                    <Sparkles size={16} />
                                    {loading ? 'Analyzing...' : 'Analyze'}
                                </button>
                                <button
                                    onClick={() => analyzeQuery('RECTIFY')}
                                    disabled={loading || !sql.trim()}
                                    className="w-full bg-warning hover:opacity-90 text-white font-bold py-2 px-4 rounded disabled:opacity-50"
                                >
                                    Rectify
                                </button>
                                <button
                                    onClick={() => analyzeQuery('OPTIMIZE')}
                                    disabled={loading || !sql.trim()}
                                    className="w-full bg-success hover:opacity-90 text-white font-bold py-2 px-4 rounded disabled:opacity-50"
                                >
                                    Optimize
                                </button>
                            </div>
                        </div>
                    </div>

                    {/* Output Panel */}
                    <div className="lg:col-span-2 bg-surface border border-highlight rounded-lg overflow-hidden flex flex-col">
                        <div className="bg-surface border-b border-highlight px-4 py-3">
                            <h2 className="font-semibold flex items-center gap-2">
                                <Zap size={18} className="text-info" />
                                Analysis Results
                            </h2>
                        </div>

                        {!analysis && !loading && (
                            <div className="flex-1 flex items-center justify-center text-textSecondary p-8 text-center">
                                <div>
                                    <Sparkles size={48} className="mx-auto mb-4 opacity-20" />
                                    <p>Analyze a query to see corrections, optimizations, and predictions.</p>
                                </div>
                            </div>
                        )}

                        {loading && (
                            <div className="flex-1 flex items-center justify-center">
                                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-accent"></div>
                            </div>
                        )}

                        {analysis && !loading && (
                            <div className="flex-1 flex flex-col overflow-hidden">
                                {/* Tabs */}
                                <div className="border-b border-highlight flex gap-0 overflow-x-auto">
                                    {[
                                        { id: 'corrected', label: 'Corrected', icon: CheckCircle2 },
                                        { id: 'optimized', label: 'Optimized', icon: TrendingDown },
                                        { id: 'changes', label: 'Changes', icon: Code },
                                        { id: 'risks', label: 'Risks', icon: AlertTriangle },
                                        { id: 'predictions', label: 'Predictions', icon: Zap },
                                        { id: 'explanations', label: 'Explanations', icon: Sparkles },
                                    ].map(tab => (
                                        <button
                                            key={tab.id}
                                            onClick={() => setActiveTab(tab.id)}
                                            className={`px-4 py-3 border-b-2 transition-colors flex items-center gap-1 text-sm font-medium whitespace-nowrap ${
                                                activeTab === tab.id
                                                    ? 'border-accent text-accent'
                                                    : 'border-transparent text-textSecondary hover:text-textMain'
                                            }`}
                                        >
                                            <tab.icon size={16} />
                                            {tab.label}
                                        </button>
                                    ))}
                                </div>

                                {/* Tab Content */}
                                <div className="flex-1 p-4 overflow-y-auto space-y-4">
                                    {/* Corrected SQL */}
                                    {activeTab === 'corrected' && (
                                        <div className="bg-green-50 border border-green-200 rounded p-4">
                                            <h4 className="font-semibold text-green-900 mb-2">Corrected SQL</h4>
                                            <pre className="text-xs text-green-800 overflow-auto max-h-64 font-mono bg-white p-2 rounded">
                                                {analysis.correctedSql || 'No corrections needed'}
                                            </pre>
                                            <button
                                                onClick={() => copyToClipboard(analysis.correctedSql || '')}
                                                className="mt-2 text-xs bg-green-200 hover:bg-green-300 text-green-900 px-3 py-1 rounded flex items-center gap-1"
                                            >
                                                <Copy size={14} /> Copy
                                            </button>
                                        </div>
                                    )}

                                    {/* Optimized SQL */}
                                    {activeTab === 'optimized' && (
                                        <div className="bg-blue-50 border border-blue-200 rounded p-4">
                                            <h4 className="font-semibold text-blue-900 mb-2">Optimized SQL</h4>
                                            <pre className="text-xs text-blue-800 overflow-auto max-h-64 font-mono bg-white p-2 rounded">
                                                {analysis.optimizedSql || 'No optimizations available'}
                                            </pre>
                                            <button
                                                onClick={() => copyToClipboard(analysis.optimizedSql || '')}
                                                className="mt-2 text-xs bg-blue-200 hover:bg-blue-300 text-blue-900 px-3 py-1 rounded flex items-center gap-1"
                                            >
                                                <Copy size={14} /> Copy
                                            </button>
                                        </div>
                                    )}

                                    {/* Changes */}
                                    {activeTab === 'changes' && (
                                        <div className="space-y-3">
                                            {(analysis.changes || []).length === 0 ? (
                                                <p className="text-textSecondary">No changes applied</p>
                                            ) : (
                                                analysis.changes.map((change, idx) => (
                                                    <div key={idx} className="bg-background border-l-4 border-accent p-3 rounded">
                                                        <span className="inline-block bg-accent text-white text-xs px-2 py-1 rounded font-bold mb-2">
                                                            {change.category}
                                                        </span>
                                                        <p className="font-semibold text-sm mb-1">{change.reason}</p>
                                                        <div className="text-xs text-textSecondary space-y-1 font-mono">
                                                            <p><strong>Before:</strong> {change.before}</p>
                                                            <p><strong>After:</strong> {change.after}</p>
                                                        </div>
                                                    </div>
                                                ))
                                            )}
                                        </div>
                                    )}

                                    {/* Risk Flags */}
                                    {activeTab === 'risks' && (
                                        <div className="space-y-3">
                                            {(analysis.riskFlags || []).length === 0 ? (
                                                <p className="text-success font-semibold">✓ No risk flags detected</p>
                                            ) : (
                                                analysis.riskFlags.map((flag, idx) => {
                                                    const severityColors = {
                                                        LOW: 'bg-yellow-50 border-yellow-200',
                                                        MEDIUM: 'bg-orange-50 border-orange-200',
                                                        HIGH: 'bg-red-50 border-red-200',
                                                    };
                                                    const textColors = {
                                                        HIGH: 'bg-red-200 text-red-900',
                                                        MEDIUM: 'bg-orange-200 text-orange-900',
                                                        LOW: 'bg-yellow-200 text-yellow-900',
                                                    };
                                                    return (
                                                        <div key={idx} className={`border rounded p-3 ${severityColors[flag.severity]}`}>
                                                            <div className="flex items-start justify-between">
                                                                <div>
                                                                    <p className="font-bold text-sm">{flag.type}</p>
                                                                    <p className="text-xs mt-1">{flag.message}</p>
                                                                </div>
                                                                <span className={`text-xs font-bold px-2 py-1 rounded ${textColors[flag.severity]}`}>
                                                                    {flag.severity}
                                                                </span>
                                                            </div>
                                                        </div>
                                                    );
                                                })
                                            )}
                                        </div>
                                    )}

                                    {/* Predictions */}
                                    {activeTab === 'predictions' && (
                                        <div className="grid grid-cols-2 gap-3">
                                            <div className="bg-blue-50 border border-blue-200 rounded p-3">
                                                <p className="text-xs text-blue-900 font-semibold">Runtime</p>
                                                <p className="text-lg font-bold text-blue-900">{analysis.predictions?.estimatedRuntime || 'N/A'}</p>
                                            </div>
                                            <div className="bg-orange-50 border border-orange-200 rounded p-3">
                                                <p className="text-xs text-orange-900 font-semibold">Spill Risk</p>
                                                <p className="text-lg font-bold text-orange-900">{(analysis.predictions?.spillRiskPercent || 0).toFixed(1)}%</p>
                                            </div>
                                            <div className="bg-red-50 border border-red-200 rounded p-3">
                                                <p className="text-xs text-red-900 font-semibold">Scan Risk</p>
                                                <p className="text-lg font-bold text-red-900">{(analysis.predictions?.scanRiskPercent || 0).toFixed(1)}%</p>
                                            </div>
                                            <div className="bg-yellow-50 border border-yellow-200 rounded p-3">
                                                <p className="text-xs text-yellow-900 font-semibold">Queue Risk</p>
                                                <p className="text-lg font-bold text-yellow-900">{(analysis.predictions?.queueRiskPercent || 0).toFixed(1)}%</p>
                                            </div>
                                            <div className="bg-green-50 border border-green-200 rounded p-3 col-span-2">
                                                <p className="text-xs text-green-900 font-semibold">Confidence</p>
                                                <p className="text-lg font-bold text-green-900">{(analysis.predictions?.confidence || 0).toFixed(1)}%</p>
                                            </div>
                                        </div>
                                    )}

                                    {/* Explanations */}
                                    {activeTab === 'explanations' && (
                                        <div className="space-y-4">
                                            {analysis.explanations?.corrections && analysis.explanations.corrections.length > 0 && (
                                                <div>
                                                    <h4 className="font-semibold text-accent mb-2">Corrections</h4>
                                                    <ul className="list-disc list-inside space-y-1 text-sm text-textSecondary">
                                                        {analysis.explanations.corrections.map((exp, idx) => (
                                                            <li key={idx}>{exp}</li>
                                                        ))}
                                                    </ul>
                                                </div>
                                            )}
                                            {analysis.explanations?.optimizations && analysis.explanations.optimizations.length > 0 && (
                                                <div>
                                                    <h4 className="font-semibold text-success mb-2">Optimizations</h4>
                                                    <ul className="list-disc list-inside space-y-1 text-sm text-textSecondary">
                                                        {analysis.explanations.optimizations.map((exp, idx) => (
                                                            <li key={idx}>{exp}</li>
                                                        ))}
                                                    </ul>
                                                </div>
                                            )}
                                            {analysis.explanations?.performanceReasoning && analysis.explanations.performanceReasoning.length > 0 && (
                                                <div>
                                                    <h4 className="font-semibold text-info mb-2">Performance Reasoning</h4>
                                                    <ul className="list-disc list-inside space-y-1 text-sm text-textSecondary">
                                                        {analysis.explanations.performanceReasoning.map((exp, idx) => (
                                                            <li key={idx}>{exp}</li>
                                                        ))}
                                                    </ul>
                                                </div>
                                            )}
                                        </div>
                                    )}
                                </div>
                            </div>
                        )}

                        {/* Feedback */}
                        {analysis && !loading && (
                            <div className="border-t border-highlight p-4 flex items-center justify-between">
                                <span className="text-sm font-semibold">Rate this analysis:</span>
                                <div className="flex gap-2">
                                    {[1, 2, 3, 4, 5].map(rating => (
                                        <button
                                            key={rating}
                                            onClick={() => submitFeedback(rating)}
                                            className="w-8 h-8 rounded-full bg-background hover:bg-accent hover:text-white border border-highlight text-center text-xs font-bold transition-colors"
                                        >
                                            {rating}
                                        </button>
                                    ))}
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default QueryAnalyzer;
