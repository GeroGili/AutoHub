from django.contrib import admin
from .models import User


@admin.register(User)
class UserAdmin(admin.ModelAdmin):
    list_display = ('id', 'username', 'nombre_completo', 'email', 'rol', 'taller_id', 'proveedor_id')
    list_filter = ('rol',)
    search_fields = ('username', 'email', 'nombre_completo')
