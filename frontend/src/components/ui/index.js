import DataTable from './DataTable.vue'
import ConfirmDialog from './ConfirmDialog.vue'
import MetricCard from './MetricCard.vue'
import MetricGrid from './MetricGrid.vue'
import ResultMessage from './ResultMessage.vue'
import RecordDialog from './RecordDialog.vue'
import UiButton from './UiButton.vue'
import UiField from './UiField.vue'
import UiPanel from './UiPanel.vue'
import UiTag from './UiTag.vue'
import UiToolbar from './UiToolbar.vue'

const components = {
  DataTable,
  ConfirmDialog,
  MetricCard,
  MetricGrid,
  ResultMessage,
  RecordDialog,
  UiButton,
  UiField,
  UiPanel,
  UiTag,
  UiToolbar
}

export function installUi(app) {
  Object.entries(components).forEach(([name, component]) => {
    app.component(name, component)
  })
}
