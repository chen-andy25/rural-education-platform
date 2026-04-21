import { Col, Row } from 'antd';
import MetricCard from './MetricCard';
import StatCardSkeleton from '../StatCardSkeleton';

const MetricGrid = ({ items = [], loading = false, columns = 3 }) => {
    const span = {
        xs: 24,
        md: columns === 4 ? 12 : 12,
        xl: Math.floor(24 / columns)
    };

    const placeholders = Array.from({ length: items.length || columns });

    return (
        <Row gutter={[16, 16]}>
            {(loading ? placeholders : items).map((item, index) => (
                <Col key={item?.key || item?.title || index} {...(item?.span || span)}>
                    {loading ? <StatCardSkeleton /> : <MetricCard {...item} />}
                </Col>
            ))}
        </Row>
    );
};

export default MetricGrid;
