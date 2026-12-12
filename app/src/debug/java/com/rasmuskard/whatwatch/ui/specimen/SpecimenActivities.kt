package com.rasmuskard.whatwatch.ui.specimen

class ThemeSpecimenActivity : SpecimenActivity({ ThemeSpecimen() })

class ComponentSpecimenActivity : SpecimenActivity({ ComponentSpecimen() })

class TitleTextSpecimenActivity : SpecimenActivity({ TitleTextSpecimen() })

class PosterSpecimenActivity : SpecimenActivity({ PosterSpecimen() })

class GenrePickerSpecimenActivity : SpecimenActivity({ GenrePickerSpecimen() })

class VotesWheelSpecimenActivity : SpecimenActivity({ VotesWheelSpecimen() })

class RangeControlSpecimenActivity : SpecimenActivity({ RangeControlSpecimen() })

class IconSpecimenActivity : SpecimenActivity({ IconSpecimen() })

class PresetNameSpecimenActivity : SpecimenActivity({ PresetNameSpecimen() })

class WhatsNewSpecimenActivity :
    SpecimenActivity({ WhatsNewSpecimen(BoardNotes, version("0.3.0")) })

class LongWhatsNewSpecimenActivity :
    SpecimenActivity({ WhatsNewSpecimen(LongNotes, version("0.1.0")) })
