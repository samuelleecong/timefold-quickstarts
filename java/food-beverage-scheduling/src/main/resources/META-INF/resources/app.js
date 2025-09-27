var autoRefreshIntervalId = null;
const dateTimeFormatter = JSJoda.DateTimeFormatter.ofPattern('HH:mm')

let demoDataId = null;
let scheduleId = null;
let loadedSchedule = null;
let previousScore = null;
let scoreStableCount = 0;
let hasAutoAnalyzed = false;

$(document).ready(function () {
  // Initialize header if function exists
  if (typeof replaceQuickstartTimefoldAutoHeaderFooter === 'function') {
    replaceQuickstartTimefoldAutoHeaderFooter();
  } else {
    // Fallback header
    $("#timefold-auto-header").html(`
      <nav class="navbar navbar-expand-lg navbar-dark bg-dark">
        <div class="container">
          <a class="navbar-brand" href="#">
            <img src="/webjars/timefold/img/timefold-logo-horizontal-negative.svg" alt="Timefold" height="30">
          </a>
          <span class="navbar-text">Food & Beverage Scheduling</span>
        </div>
      </nav>
    `);
  }

  $("#solveButton").click(function () {
    solve();
  });
  $("#stopSolvingButton").click(function () {
    stopSolving();
  });
  $("#analyzeButton").click(function () {
    analyze();
  });
  $("#generateDemoDataButton").click(function () {
    generateDemoData();
  });

  setupAjax();
});

function setupAjax() {
  // Don't set global AJAX defaults, handle per request
  
  // Extend jQuery to support $.put() and $.delete()
  jQuery.each(["put", "delete"], function (i, method) {
    jQuery[method] = function (url, data, callback, type) {
      if (jQuery.isFunction(data)) {
        type = type || callback;
        callback = data;
        data = undefined;
      }
      return jQuery.ajax({
        url: url,
        type: method,
        dataType: type,
        data: data,
        success: callback
      });
    };
  });
}

function generateDemoData() {
  const demoSize = $("#demoSize").val();
  $.ajax({
    url: "/demo-data?size=" + demoSize,
    type: "GET",
    dataType: "json",
    success: function (schedule) {
      loadedSchedule = schedule;
      refreshSchedule(schedule);
      updateStatistics(schedule);
      showInfoMessage("Demo data generated successfully with " + schedule.employees.length + " employees and " + schedule.shifts.length + " shifts.");
    },
    error: function (xhr, ajaxOptions, thrownError) {
      showErrorMessage("Failed to generate demo data: " + xhr.responseText);
    }
  });
}

function solve() {
  if (loadedSchedule == null) {
    showErrorMessage("Please generate demo data first.");
    return;
  }

  // Reset tracking variables
  previousScore = null;
  scoreStableCount = 0;
  hasAutoAnalyzed = false;

  $.ajax({
    url: "/schedules/solve",
    type: "POST",
    data: JSON.stringify(loadedSchedule),
    contentType: "application/json",
    dataType: "text", // Expect plain text response (UUID)
    success: function (data) {
      scheduleId = data;
      refreshSolvingButtons(true);
      autoRefreshIntervalId = setInterval(refreshSchedule, 2000);
      showInfoMessage("🚀 Solving started... AI is optimizing your schedule!");
    },
    error: function (xhr, ajaxOptions, thrownError) {
      showErrorMessage("Failed to start solving: " + xhr.responseText);
    }
  });
}

function refreshSchedule() {
  if (scheduleId == null) {
    return;
  }

  $.ajax({
    url: "/schedules/" + scheduleId,
    type: "GET",
    dataType: "json",
    success: function (schedule) {
      loadedSchedule = schedule;
      const isSolving = schedule.solverStatus != null && schedule.solverStatus !== "NOT_SOLVING";
      refreshSolvingButtons(isSolving);
      
      // Enhanced score display with status
      const currentScore = schedule.score;
      let scoreDisplay = "Score: " + (currentScore == null ? "?" : currentScore);
      
      if (isSolving) {
        scoreDisplay += " ⚡ (Optimizing...)";
      }
      
      $("#score").html(scoreDisplay);
      
      // Check if solving completed and auto-analyze
      checkSolvingCompletion(currentScore, isSolving);
      
      updateStatistics(schedule);
      visualizeSchedule(schedule);
    },
    error: function (xhr, ajaxOptions, thrownError) {
      showErrorMessage("Failed to refresh schedule: " + xhr.responseText);
    }
  });
}

function checkSolvingCompletion(currentScore, isSolving) {
  // Check if score has stabilized (same score for 3 consecutive checks)
  if (currentScore !== null) {
    if (currentScore === previousScore) {
      scoreStableCount++;
    } else {
      scoreStableCount = 0;
      previousScore = currentScore;
    }
    
    // If score is stable for 3 checks AND not actively solving, consider it complete
    if ((scoreStableCount >= 3 || !isSolving) && !hasAutoAnalyzed) {
      hasAutoAnalyzed = true;
      
      // Stop auto-refresh
      if (autoRefreshIntervalId) {
        clearInterval(autoRefreshIntervalId);
        autoRefreshIntervalId = null;
      }
      
      // Show completion message
      showSolvingCompletionMessage(currentScore);
      
      // Auto-trigger analysis
      setTimeout(function() {
        autoAnalyze();
      }, 1000);
    }
  }
}

function showSolvingCompletionMessage(score) {
  let message = "✅ Solving completed!";
  let messageType = "success";
  
  if (score && score.includes("0hard")) {
    message = "🎉 PERFECT SOLUTION FOUND! All constraints satisfied! Score: " + score;
    messageType = "success";
    
    // Add celebration styling
    $("#score").html('<span class="text-success fw-bold fs-4">🏆 ' + score + ' 🏆</span>');
  } else if (score && score.includes("hard")) {
    message = "⚠️ Solution found with constraint violations. Score: " + score;
    messageType = "warning";
  }
  
  showMessage(messageType, message);
}

function autoAnalyze() {
  if (scheduleId == null) {
    return;
  }

  $.ajax({
    url: "/schedules/analyze/" + scheduleId,
    type: "GET",
    dataType: "text",
    success: function (scoreAnalysis) {
      updateScoreAnalysis(scoreAnalysis);
      showInfoMessage("📊 Analysis complete - results updated below!");
    },
    error: function (xhr, ajaxOptions, thrownError) {
      console.warn("Auto-analysis failed:", xhr.responseText);
    }
  });
}

function stopSolving() {
  if (scheduleId == null) {
    return;
  }

  $.ajax({
    url: "/schedules/solve/" + scheduleId,
    type: "DELETE",
    dataType: "text",
    success: function (data) {
      refreshSolvingButtons(false);
      clearInterval(autoRefreshIntervalId);
      autoRefreshIntervalId = null;
      showInfoMessage("Solving stopped.");
    },
    error: function (xhr, ajaxOptions, thrownError) {
      showErrorMessage("Failed to stop solving: " + xhr.responseText);
    }
  });
}

function analyze() {
  if (scheduleId == null) {
    showErrorMessage("No schedule to analyze. Please solve first.");
    return;
  }

  $.ajax({
    url: "/schedules/analyze/" + scheduleId,
    type: "GET",
    dataType: "text",
    success: function (scoreAnalysis) {
      updateScoreAnalysis(scoreAnalysis);
      showInfoMessage("Score analysis updated.");
    },
    error: function (xhr, ajaxOptions, thrownError) {
      showErrorMessage("Failed to analyze score: " + xhr.responseText);
    }
  });
}

function refreshSolvingButtons(solving) {
  if (solving) {
    $("#solveButton").hide();
    $("#stopSolvingButton").show();
  } else {
    $("#solveButton").show();
    $("#stopSolvingButton").hide();
  }
}

function updateStatistics(schedule) {
  if (schedule == null) {
    return;
  }

  $("#totalEmployees").text(schedule.employees ? schedule.employees.length : 0);
  $("#totalShifts").text(schedule.shifts ? schedule.shifts.length : 0);
  
  let understaffedCount = 0;
  let missingCertCount = 0;
  
  if (schedule.shifts) {
    schedule.shifts.forEach(shift => {
      const assignedCount = shift.assignedEmployees ? shift.assignedEmployees.length : 0;
      if (assignedCount < shift.requiredStaffCount) {
        understaffedCount++;
      }
      
      if (shift.requiredCertifications && shift.assignedEmployees) {
        const availableCerts = new Set();
        shift.assignedEmployees.forEach(emp => {
          if (emp.certifications) {
            emp.certifications.forEach(cert => availableCerts.add(cert));
          }
        });
        
        shift.requiredCertifications.forEach(reqCert => {
          if (!availableCerts.has(reqCert)) {
            missingCertCount++;
          }
        });
      }
    });
  }
  
  // Enhanced display with success indicators
  if (understaffedCount === 0 && missingCertCount === 0) {
    $("#understaffedShifts").html('<span class="text-success fw-bold">✅ ' + understaffedCount + '</span>');
    $("#missingCertifications").html('<span class="text-success fw-bold">✅ ' + missingCertCount + '</span>');
  } else {
    $("#understaffedShifts").html('<span class="text-danger">' + understaffedCount + '</span>');
    $("#missingCertifications").html('<span class="text-danger">' + missingCertCount + '</span>');
  }
}

function visualizeSchedule(schedule) {
  if (schedule == null || schedule.shifts == null) {
    $("#scheduleVisualization").html('<div class="text-muted text-center">No schedule data to display</div>');
    return;
  }

  // Group shifts by restaurant and day
  const restaurantGroups = {};
  schedule.shifts.forEach(shift => {
    const restaurantName = shift.restaurant.name;
    const startDate = shift.startTime.substring(0, 10); // Get date part
    
    if (!restaurantGroups[restaurantName]) {
      restaurantGroups[restaurantName] = {};
    }
    if (!restaurantGroups[restaurantName][startDate]) {
      restaurantGroups[restaurantName][startDate] = [];
    }
    restaurantGroups[restaurantName][startDate].push(shift);
  });

  let html = '<div class="row">';
  
  Object.keys(restaurantGroups).forEach(restaurantName => {
    html += '<div class="col-md-6 mb-3">';
    html += '<div class="card">';
    html += '<div class="card-header"><h5>' + restaurantName + '</h5></div>';
    html += '<div class="card-body">';
    
    Object.keys(restaurantGroups[restaurantName]).forEach(date => {
      html += '<h6 class="text-muted">' + formatDate(date) + '</h6>';
      html += '<div class="mb-2">';
      
      restaurantGroups[restaurantName][date].forEach(shift => {
        const startTime = formatTime(shift.startTime);
        const endTime = formatTime(shift.endTime);
        const assignedCount = shift.assignedEmployees ? shift.assignedEmployees.length : 0;
        const requiredCount = shift.requiredStaffCount;
        
        let badgeClass = 'bg-success';
        if (assignedCount < requiredCount) {
          badgeClass = 'bg-warning';
        } else if (assignedCount > requiredCount) {
          badgeClass = 'bg-info';
        }
        
        html += '<div class="d-inline-block me-2 mb-1">';
        html += '<span class="badge ' + badgeClass + '">';
        html += startTime + '-' + endTime + ' (' + assignedCount + '/' + requiredCount + ')';
        html += '</span>';
        html += '</div>';
      });
      
      html += '</div>';
    });
    
    html += '</div></div></div>';
  });
  
  html += '</div>';
  $("#scheduleVisualization").html(html);
}

function updateScoreAnalysis(scoreAnalysis) {
  if (scoreAnalysis == null || scoreAnalysis === '') {
    $("#scoreAnalysisPanel .card-body").html('<div class="text-muted">No analysis available</div>');
    $("#constraintViolationsBody").html('<tr><td colspan="4" class="text-muted text-center">No constraint analysis available</td></tr>');
    return;
  }

  // Since scoreAnalysis is a text string like "Score analysis for schedule xxx: 0hard/0medium/15soft"
  // Extract and display the score information
  let scoreMatch = scoreAnalysis.match(/(\d+)hard\/(\d+)medium\/(\d+)soft/);
  let scoreHtml = '<div class="alert alert-info">';
  
  if (scoreMatch) {
    const hardScore = scoreMatch[1];
    const mediumScore = scoreMatch[2]; 
    const softScore = scoreMatch[3];
    
    scoreHtml += '<div class="row text-center">';
    scoreHtml += '<div class="col-4"><strong>Hard Constraints:</strong><br>';
    scoreHtml += '<span class="' + (hardScore === '0' ? 'text-success' : 'text-danger') + ' fs-4">' + hardScore + '</span></div>';
    scoreHtml += '<div class="col-4"><strong>Medium Constraints:</strong><br>';
    scoreHtml += '<span class="' + (mediumScore === '0' ? 'text-success' : 'text-warning') + ' fs-4">' + mediumScore + '</span></div>';
    scoreHtml += '<div class="col-4"><strong>Soft Score:</strong><br>';
    scoreHtml += '<span class="text-info fs-4">' + softScore + '</span></div>';
    scoreHtml += '</div>';
    
    if (hardScore === '0' && mediumScore === '0') {
      scoreHtml += '<div class="mt-2 text-center"><strong class="text-success">🎉 All hard constraints satisfied!</strong></div>';
    }
  } else {
    scoreHtml += '<div class="text-center">' + scoreAnalysis + '</div>';
  }
  
  scoreHtml += '</div>';
  $("#scoreAnalysisPanel .card-body").html(scoreHtml);

  // For now, show that no detailed constraint breakdown is available
  let constraintHtml = '<tr><td colspan="4" class="text-muted text-center">Detailed constraint analysis not available - see score summary above</td></tr>';
  $("#constraintViolationsBody").html(constraintHtml);
}

function formatDate(dateString) {
  const date = new Date(dateString);
  return date.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
}

function formatTime(dateTimeString) {
  const dateTime = new Date(dateTimeString);
  return dateTime.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', hour12: false });
}

function showInfoMessage(message) {
  showMessage("info", message);
}

function showErrorMessage(message) {
  showMessage("danger", message);
}

function showMessage(type, message) {
  // Enhanced styling for success messages
  let extraClasses = '';
  if (type === 'success' && message.includes('PERFECT SOLUTION')) {
    extraClasses = ' border-success shadow-lg fs-5 text-center';
  }
  
  const alertHtml = '<div class="alert alert-' + type + ' alert-dismissible fade show' + extraClasses + '" role="alert">' +
                   message +
                   '<button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>' +
                   '</div>';
  
  $("#notificationPanel").html(alertHtml);
  
  // Keep perfect solution messages longer
  const timeout = message.includes('PERFECT SOLUTION') ? 10000 : 5000;
  setTimeout(function() {
    $("#notificationPanel .alert").fadeOut();
  }, timeout);
}