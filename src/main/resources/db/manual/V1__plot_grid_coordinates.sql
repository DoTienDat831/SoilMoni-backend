-- Run once against databases created with the previous Plot.rows/columns fields.
-- Preserve the previous column count while converting each plot to a zero-based position.
ALTER TABLE farm.plots ADD COLUMN IF NOT EXISTS row_index integer;
ALTER TABLE farm.plots ADD COLUMN IF NOT EXISTS column_index integer;

WITH ranked_plots AS (
    SELECT plot_id,
           ROW_NUMBER() OVER (PARTITION BY site_id ORDER BY name, plot_id) - 1 AS position_index,
           GREATEST(COALESCE(MAX("columns") OVER (PARTITION BY site_id), 1), 1) AS column_count
    FROM farm.plots
)
UPDATE farm.plots AS plot
SET row_index = ranked.position_index / ranked.column_count,
    column_index = ranked.position_index % ranked.column_count
FROM ranked_plots AS ranked
WHERE plot.plot_id = ranked.plot_id
  AND (plot.row_index IS NULL OR plot.column_index IS NULL);

ALTER TABLE farm.plots ALTER COLUMN row_index SET NOT NULL;
ALTER TABLE farm.plots ALTER COLUMN column_index SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uk_plot_site_position
    ON farm.plots (site_id, row_index, column_index);
