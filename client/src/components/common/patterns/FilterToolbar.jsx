import styles from './common-patterns.module.css';

const FilterToolbar = ({ filters, actions, compact = false }) => {
    return (
        <div className={[styles.filterToolbar, compact && styles.filterToolbarCompact].filter(Boolean).join(' ')}>
            <div className={styles.filterPrimary}>{filters}</div>
            {actions ? <div className={styles.filterActions}>{actions}</div> : null}
        </div>
    );
};

export default FilterToolbar;
