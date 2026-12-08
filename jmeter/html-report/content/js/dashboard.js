/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 100.0, "KoPercent": 0.0};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [1.0, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [1.0, 500, 1500, "PUT /api/bookings/{id}/cancel (Cleanup Booking)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/bookings/my-bookings"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/equipment (All Listings)"], "isController": false}, {"data": [1.0, 500, 1500, "PUT /api/equipment/{id} (Update Listing)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/equipment/my-equipment (Unauthenticated -> Expect 401)"], "isController": false}, {"data": [1.0, 500, 1500, "POST /api/bookings (Farmer Books Equipment)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/bookings/{id}/payment-status"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/admin/stats (Admin)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/admin/kafka/dlt (DLT Queue)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/equipment/my-equipment (Owner)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/equipment/{id}"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/equipment/available"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/admin/users (Paginated)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/equipment/nearby (Haversine 25km)"], "isController": false}, {"data": [1.0, 500, 1500, "POST /api/equipment (Create Listing)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /public/health"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/admin/stats (Farmer -> Expect 403 Forbidden)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/admin/bookings (Paginated)"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/reviews/equipment/{equipmentId}"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/users/email/{email} (Farmer Profile)"], "isController": false}, {"data": [1.0, 500, 1500, "DELETE /api/equipment/{id} (Cleanup Listing)"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 69, 0, 0.0, 58.30434782608697, 2, 381, 40.0, 137.0, 177.5, 381.0, 15.306122448979592, 89.3110598519299, 3.231018120563443], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["PUT /api/bookings/{id}/cancel (Cleanup Booking)", 1, 0, 0.0, 124.0, 124, 124, 124.0, 124.0, 124.0, 124.0, 8.064516129032258, 6.213772681451613, 2.2681451612903225], "isController": false}, {"data": ["GET /api/bookings/my-bookings", 2, 0, 0.0, 163.5, 121, 206, 163.5, 206.0, 206.0, 206.0, 2.5839793281653747, 3.1189437984496124, 0.6712290051679587], "isController": false}, {"data": ["GET /api/equipment (All Listings)", 10, 0, 0.0, 54.0, 39, 90, 48.0, 87.70000000000002, 90.0, 90.0, 6.662225183211192, 111.59227181878748, 1.01494836775483], "isController": false}, {"data": ["PUT /api/equipment/{id} (Update Listing)", 1, 0, 0.0, 110.0, 110, 110, 110.0, 110.0, 110.0, 110.0, 9.09090909090909, 7.998934659090909, 2.9651988636363638], "isController": false}, {"data": ["GET /api/equipment/my-equipment (Unauthenticated -> Expect 401)", 1, 0, 0.0, 14.0, 14, 14, 14.0, 14.0, 14.0, 14.0, 71.42857142857143, 23.018973214285715, 9.974888392857142], "isController": false}, {"data": ["POST /api/bookings (Farmer Books Equipment)", 1, 0, 0.0, 381.0, 381, 381, 381.0, 381.0, 381.0, 381.0, 2.6246719160104988, 2.150488024934383, 0.966309875328084], "isController": false}, {"data": ["GET /api/bookings/{id}/payment-status", 1, 0, 0.0, 137.0, 137, 137, 137.0, 137.0, 137.0, 137.0, 7.299270072992701, 3.335994525547445, 1.518305200729927], "isController": false}, {"data": ["GET /api/admin/stats (Admin)", 1, 0, 0.0, 134.0, 134, 134, 134.0, 134.0, 134.0, 134.0, 7.462686567164179, 4.56943796641791, 1.3919659514925373], "isController": false}, {"data": ["GET /api/admin/kafka/dlt (DLT Queue)", 1, 0, 0.0, 101.0, 101, 101, 101.0, 101.0, 101.0, 101.0, 9.900990099009901, 6.39116646039604, 2.030476485148515], "isController": false}, {"data": ["GET /api/equipment/my-equipment (Owner)", 1, 0, 0.0, 135.0, 135, 135, 135.0, 135.0, 135.0, 135.0, 7.407407407407407, 34.79456018518518, 1.519097222222222], "isController": false}, {"data": ["GET /api/equipment/{id}", 10, 0, 0.0, 10.3, 7, 19, 8.0, 18.6, 19.0, 19.0, 7.423904974016332, 8.960885300668151, 1.1454853377876764], "isController": false}, {"data": ["GET /api/equipment/available", 10, 0, 0.0, 49.3, 36, 74, 46.0, 73.10000000000001, 74.0, 74.0, 7.2727272727272725, 121.81818181818181, 1.1789772727272727], "isController": false}, {"data": ["GET /api/admin/users (Paginated)", 1, 0, 0.0, 149.0, 149, 149, 149.0, 149.0, 149.0, 149.0, 6.7114093959731544, 26.727663590604028, 1.3501468120805369], "isController": false}, {"data": ["GET /api/equipment/nearby (Haversine 25km)", 2, 0, 0.0, 147.0, 120, 174, 147.0, 174.0, 174.0, 174.0, 2.9069767441860463, 41.26828215843024, 0.8942360101744187], "isController": false}, {"data": ["POST /api/equipment (Create Listing)", 1, 0, 0.0, 181.0, 181, 181, 181.0, 181.0, 181.0, 181.0, 5.524861878453039, 4.818068024861879, 12.447125345303867], "isController": false}, {"data": ["GET /public/health", 10, 0, 0.0, 10.299999999999999, 2, 59, 5.5, 53.80000000000002, 59.0, 59.0, 6.5274151436031325, 2.129059236292428, 0.9944109007832898], "isController": false}, {"data": ["GET /api/admin/stats (Farmer -> Expect 403 Forbidden)", 1, 0, 0.0, 107.0, 107, 107, 107.0, 107.0, 107.0, 107.0, 9.345794392523365, 4.079658294392523, 1.8162237149532712], "isController": false}, {"data": ["GET /api/admin/bookings (Paginated)", 1, 0, 0.0, 100.0, 100, 100, 100.0, 100.0, 100.0, 100.0, 10.0, 19.51171875, 2.041015625], "isController": false}, {"data": ["GET /api/reviews/equipment/{equipmentId}", 10, 0, 0.0, 9.5, 5, 16, 8.0, 15.9, 16.0, 16.0, 7.429420505200594, 2.4958209509658245, 1.2043787147102525], "isController": false}, {"data": ["GET /api/users/email/{email} (Farmer Profile)", 2, 0, 0.0, 117.5, 112, 123, 117.5, 123.0, 123.0, 123.0, 3.2, 2.246875, 0.875], "isController": false}, {"data": ["DELETE /api/equipment/{id} (Cleanup Listing)", 1, 0, 0.0, 160.0, 160, 160, 160.0, 160.0, 160.0, 160.0, 6.25, 1.66015625, 1.74560546875], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": []}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 69, 0, "", "", "", "", "", "", "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
