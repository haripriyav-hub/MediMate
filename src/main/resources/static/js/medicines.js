requireAuth();

async function saveMedicine() {
  const name      = document.getElementById('medName')?.value.trim();
  const dosage    = document.getElementById('dosage')?.value.trim();
  const frequency = document.getElementById('frequency')?.value;
  const startDate = document.getElementById('startDate')?.value;
  const endDate   = document.getElementById('endDate')?.value;
  const notes     = document.getElementById('notes')?.value.trim();
  const times     = Array.from(document.querySelectorAll('#timePills input[type=time]'))
                         .map(i => i.value);

  if (!name)      { alert('Please enter a medicine name.'); return; }
  if (!dosage)    { alert('Please enter a dosage.'); return; }
  if (!frequency) { alert('Please select a frequency.'); return; }

  const payload = { name, dosage, frequency, startDate: startDate||null,
                    endDate: endDate||null, notes, reminderTimes: times };

  const res = await apiFetch('/api/medicines', {
    method: 'POST',
    body: JSON.stringify(payload)
  });

  if (res.success) {
    window.location.href = 'medicines.html';
  } else {
    alert(res.message || 'Failed to save medicine.');
  }
}

async function loadMedicines() {
  const res = await apiFetch('/api/medicines');
  if (!res.success) throw new Error(res.message || 'Could not load medicines');
  return res.data;
}

async function deleteMedicine(id) {
  if (!confirm('Delete this medicine and all its schedules?')) return;
  const res = await apiFetch('/api/medicines/' + id, { method: 'DELETE' });
  if (res.success) location.reload();
  else alert(res.message || 'Delete failed');
}
