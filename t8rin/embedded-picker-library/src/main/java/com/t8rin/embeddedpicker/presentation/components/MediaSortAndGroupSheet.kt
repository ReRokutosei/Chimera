package com.t8rin.embeddedpicker.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.embeddedpicker.R
import com.t8rin.embeddedpicker.domain.model.MediaDisplayOptions
import com.t8rin.embeddedpicker.domain.model.MediaGrouping
import com.t8rin.embeddedpicker.domain.model.MediaGroupingField
import com.t8rin.embeddedpicker.domain.model.MediaOrder
import com.t8rin.embeddedpicker.domain.model.MediaOrderField
import com.t8rin.embeddedpicker.domain.model.OrderType
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MediaSortAndGroupSheet(
    displayOptions: MediaDisplayOptions,
    onOrderChange: (MediaOrder) -> Unit,
    onGroupingChange: (MediaGrouping) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.sort_and_group),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    text = { Text(stringResource(R.string.sort_by)) }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    text = { Text(stringResource(R.string.group_by)) }
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                if (page == 0) {
                    SortOptionsPage(
                        order = displayOptions.order,
                        onOrderChange = onOrderChange
                    )
                } else {
                    GroupOptionsPage(
                        grouping = displayOptions.grouping,
                        onGroupingChange = onGroupingChange
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SortOptionsPage(
    order: MediaOrder,
    onOrderChange: (MediaOrder) -> Unit
) {
    val fields = listOf(
        MediaOrderField.DATE_MODIFIED to R.string.order_date_modified,
        MediaOrderField.DATE_TAKEN to R.string.order_date_taken,
        MediaOrderField.SIZE to R.string.order_size,
        MediaOrderField.LABEL to R.string.order_label,
        MediaOrderField.EXTENSION to R.string.order_extension
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fields.forEach { (field, labelRes) ->
                FilterChip(
                    selected = order.field == field,
                    onClick = { onOrderChange(order.copy(field = field)) },
                    label = { Text(stringResource(labelRes)) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        OrderDirectionSelector(
            orderType = order.orderType,
            onOrderTypeChange = { onOrderChange(order.copy(orderType = it)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupOptionsPage(
    grouping: MediaGrouping,
    onGroupingChange: (MediaGrouping) -> Unit
) {
    val fields = listOf(
        MediaGroupingField.DAY to R.string.group_day,
        MediaGroupingField.MONTH to R.string.group_month,
        MediaGroupingField.YEAR to R.string.group_year,
        MediaGroupingField.MIME_TYPE to R.string.group_mime_type,
        MediaGroupingField.EXTENSION to R.string.group_extension,
        MediaGroupingField.ALL to R.string.group_all
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fields.forEach { (field, labelRes) ->
                FilterChip(
                    selected = grouping.field == field,
                    onClick = { onGroupingChange(grouping.copy(field = field)) },
                    label = { Text(stringResource(labelRes)) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        if (grouping.field != MediaGroupingField.ALL) {
            OrderDirectionSelector(
                orderType = grouping.orderType,
                onOrderTypeChange = { onGroupingChange(grouping.copy(orderType = it)) }
            )
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun OrderDirectionSelector(
    orderType: OrderType,
    onOrderTypeChange: (OrderType) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = orderType == OrderType.DESC,
            onClick = { onOrderTypeChange(OrderType.DESC) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.order_descending))
            }
        }
        SegmentedButton(
            selected = orderType == OrderType.ASC,
            onClick = { onOrderTypeChange(OrderType.ASC) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.order_ascending))
            }
        }
    }
}
