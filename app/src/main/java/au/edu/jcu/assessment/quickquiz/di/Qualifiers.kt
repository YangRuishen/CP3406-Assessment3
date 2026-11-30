package au.edu.jcu.assessment.quickquiz.di

import javax.inject.Qualifier

/** Marks the dispatcher used for disk and network work. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
