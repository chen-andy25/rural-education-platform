const COLORS = ['#5D7052', '#C18C5D', '#A85448', '#7A6E5D', '#8B9E7C', '#D4A574', '#6B7F5E', '#9E8B78'];

const chartContainerStyle = {
    width: '100%',
    minWidth: 0
};

const chartSvgStyle = {
    display: 'block',
    width: '100%',
    height: 'auto'
};

const chartLegendStyle = {
    display: 'flex',
    flexWrap: 'wrap',
    gap: '8px 16px',
    marginTop: 8
};

function PieChart({ data = [], title, width = 300, height = 200 }) {
    if (!data || data.length === 0) return null;

    const total = data.reduce((sum, item) => sum + (item.value || 0), 0);
    const cx = width / 2;
    const cy = height / 2;
    const radius = Math.min(width, height) / 2 - 20;

    const slices = data.reduce(
        (acc, item, index) => {
            const percentage = total > 0 ? (item.value / total) : 0;
            const angle = percentage * 2 * Math.PI;
            const startAngle = acc.currentAngle;
            const endAngle = startAngle + angle;

            const x1 = cx + radius * Math.cos(startAngle);
            const y1 = cy + radius * Math.sin(startAngle);
            const x2 = cx + radius * Math.cos(endAngle);
            const y2 = cy + radius * Math.sin(endAngle);
            const largeArc = angle > Math.PI ? 1 : 0;

            const pathData = [
                `M ${cx} ${cy}`,
                `L ${x1} ${y1}`,
                `A ${radius} ${radius} 0 ${largeArc} 1 ${x2} ${y2}`,
                'Z'
            ].join(' ');

            return {
                currentAngle: endAngle,
                slices: [
                    ...acc.slices,
                    {
                        ...item,
                        pathData,
                        color: item.color || COLORS[index % COLORS.length],
                        percentage: (percentage * 100).toFixed(1)
                    }
                ]
            };
        },
        { currentAngle: -Math.PI / 2, slices: [] }
    ).slices;

    return (
        <div style={chartContainerStyle}>
            {title ? <div style={{ marginBottom: 12, fontWeight: 700 }}>{title}</div> : null}
            <svg
                width={width}
                height={height}
                viewBox={`0 0 ${width} ${height}`}
                preserveAspectRatio="xMidYMid meet"
                style={chartSvgStyle}
            >
                {slices.map((slice, i) => (
                    <path key={i} d={slice.pathData} fill={slice.color} stroke="#FDFCF8" strokeWidth={2}>
                        <title>{slice.name}: {slice.value} ({slice.percentage}%)</title>
                    </path>
                ))}
                <circle cx={cx} cy={cy} r={radius * 0.45} fill="#FDFCF8" />
                <text x={cx} y={cy - 4} textAnchor="middle" fontSize="14" fontWeight="bold" fill="#2C2C24">{total}</text>
                <text x={cx} y={cy + 14} textAnchor="middle" fontSize="11" fill="#78786C">总计</text>
            </svg>
            <div style={chartLegendStyle}>
                {slices.map((slice, i) => (
                    <div key={i} style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 12 }}>
                        <span style={{ display: 'inline-block', width: 10, height: 10, borderRadius: 2, background: slice.color }} />
                        <span>{slice.name}: {slice.value}</span>
                    </div>
                ))}
            </div>
        </div>
    );
}

function BarChart({ data = [], title, width = 400, height = 200, barColor = '#5D7052' }) {
    if (!data || data.length === 0) return null;

    const padding = { top: 20, right: 20, bottom: 40, left: 50 };
    const chartWidth = width - padding.left - padding.right;
    const chartHeight = height - padding.top - padding.bottom;
    const maxValue = Math.max(...data.map(d => d.value), 1);
    const gridValues = Array.from({ length: 5 }, (_, index) => Math.round((maxValue / 4) * index));

    return (
        <div style={chartContainerStyle}>
            {title ? <div style={{ marginBottom: 12, fontWeight: 700 }}>{title}</div> : null}
            <svg
                width={width}
                height={height}
                viewBox={`0 0 ${width} ${height}`}
                preserveAspectRatio="xMidYMid meet"
                style={chartSvgStyle}
            >
                <g transform={`translate(${padding.left}, ${padding.top})`}>
                    {gridValues.map((value) => {
                        const y = chartHeight - (value / maxValue) * chartHeight;
                        return (
                            <g key={value}>
                                <line x1={0} y1={y} x2={chartWidth} y2={y} stroke="#f0f0f0" />
                                <text x={-8} y={y + 4} textAnchor="end" fontSize="10" fill="#999">{value}</text>
                            </g>
                        );
                    })}
                    {data.map((item, i) => {
                        const barHeight = (item.value / maxValue) * chartHeight;
                        const barWidth = Math.min(chartWidth / data.length * 0.6, 50);
                        const x = (chartWidth / data.length) * i + (chartWidth / data.length - barWidth) / 2;
                        const y = chartHeight - barHeight;
                        const color = item.color || barColor;

                        return (
                            <g key={i}>
                                <rect x={x} y={y} width={barWidth} height={barHeight} rx={4} fill={color}>
                                    <title>{item.name}: {item.value}</title>
                                </rect>
                                <text x={x + barWidth / 2} y={chartHeight + 16} textAnchor="middle" fontSize="10" fill="#78786C">
                                    {item.name.length > 5 ? item.name.substring(0, 5) + '..' : item.name}
                                </text>
                                <text x={x + barWidth / 2} y={y - 4} textAnchor="middle" fontSize="10" fontWeight="bold" fill={color}>
                                    {item.value}
                                </text>
                            </g>
                        );
                    })}
                </g>
            </svg>
        </div>
    );
}

function LineChart({ data = [], title, width = 500, height = 200, lineColor = '#1677ff' }) {
    if (!data || data.length === 0) return null;

    const padding = { top: 20, right: 20, bottom: 40, left: 45 };
    const chartWidth = width - padding.left - padding.right;
    const chartHeight = height - padding.top - padding.bottom;
    const values = data.map(d => d.value);
    const minValue = Math.min(...values) * 0.9;
    const maxValue = Math.max(...values) * 1.1;
    const range = maxValue - minValue || 1;
    const stepDivisor = Math.max(data.length - 1, 1);

    const points = data.map((item, i) => {
        const x = padding.left + (i / stepDivisor) * chartWidth;
        const y = padding.top + chartHeight - ((item.value - minValue) / range) * chartHeight;
        return { x, y, ...item };
    });

    const pathD = points.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p.x} ${p.y}`).join(' ');
    const areaD = pathD + ` L ${points[points.length - 1].x} ${padding.top + chartHeight} L ${points[0].x} ${padding.top + chartHeight} Z`;

    return (
        <div style={chartContainerStyle}>
            {title ? <div style={{ marginBottom: 12, fontWeight: 700 }}>{title}</div> : null}
            <svg
                width={width}
                height={height}
                viewBox={`0 0 ${width} ${height}`}
                preserveAspectRatio="xMidYMid meet"
                style={chartSvgStyle}
            >
                <defs>
                    <linearGradient id="areaGradient" x1="0%" y1="0%" x2="0%" y2="100%">
                        <stop offset="0%" stopColor={lineColor} stopOpacity="0.3" />
                        <stop offset="100%" stopColor={lineColor} stopOpacity="0.02" />
                    </linearGradient>
                </defs>
                <g transform={`translate(0, ${padding.top})`}>
                    {[0, 0.25, 0.5, 0.75, 1].map(pct => {
                        const y = chartHeight - pct * chartHeight;
                        const val = minValue + pct * range;
                        return (
                            <g key={pct}>
                                <line x1={padding.left} y1={y} x2={width - padding.right} y2={y} stroke="#E6DCCD" />
                                <text x={padding.left - 8} y={y + 4} textAnchor="end" fontSize="10" fill="#78786C">{val.toFixed(0)}</text>
                            </g>
                        );
                    })}
                    <path d={areaD} fill="url(#areaGradient)" />
                    <path d={pathD} fill="none" stroke={lineColor} strokeWidth={2.5} strokeLinecap="round" strokeLinejoin="round" />
                    {points.map((p, i) => (
                        <g key={i}>
                            <circle cx={p.x} cy={p.y} r={4} fill={lineColor} stroke="#FDFCF8" strokeWidth={2}>
                                <title>{p.label || p.name}: {p.value}</title>
                            </circle>
                            <text x={p.x} y={chartHeight + 16} textAnchor="middle" fontSize="10" fill="#78786C">
                                {p.label || p.name}
                            </text>
                        </g>
                    ))}
                </g>
            </svg>
        </div>
    );
}

export { PieChart, BarChart, LineChart };
