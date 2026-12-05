package com.rasmuskard.whatwatch.ui.specimen

class WhatsNewSpecimenActivity :
    SpecimenActivity({ WhatsNewSpecimen(BoardNotes, version("0.3.0")) })

class LongWhatsNewSpecimenActivity :
    SpecimenActivity({ WhatsNewSpecimen(LongNotes, version("0.1.0")) })
