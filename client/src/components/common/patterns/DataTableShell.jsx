import { Table } from 'antd';
import SurfaceCard from '../ui/SurfaceCard';
import SectionHeading from '../ui/SectionHeading';
import styles from './common-patterns.module.css';

const DataTableShell = ({
    title,
    subtitle,
    toolbar,
    summary,
    tableProps,
    children,
    className = ''
}) => {
    return (
        <SurfaceCard padded={false} className={[styles.tableShell, className].filter(Boolean).join(' ')}>
            {(title || subtitle || toolbar || summary) ? (
                <div className={styles.tableHeader}>
                    {title || subtitle ? <SectionHeading title={title} subtitle={subtitle} level={4} /> : null}
                    {toolbar}
                    {summary ? <div className={styles.tableSummary}>{summary}</div> : null}
                </div>
            ) : null}
            <div className={styles.tableWrap}>
                {tableProps ? <Table {...tableProps} /> : children}
            </div>
        </SurfaceCard>
    );
};

export default DataTableShell;
